import ExpoModulesCore
import Foundation
import UIKit
#if canImport(AlarmKit)
import AlarmKit
import SwiftUI
#endif

struct AlarmInput: Record {
  @Field var id: String = ""
  @Field var hour: Int = 0
  @Field var minute: Int = 0
  @Field var weekdays: [Int] = []
  @Field var title: String = ""
  @Field var body: String = ""
}

#if canImport(AlarmKit)
@available(iOS 26.0, *)
struct KairosAlarmMetadata: AlarmMetadata {}
#endif

/// Prayer reminders that ring like the Clock app (AlarmKit, iOS 26 and later):
/// through silent mode and Focus, full screen on the lock screen.
public class KairosAlarmModule: Module {
  public func definition() -> ModuleDefinition {
    Name("KairosAlarm")

    Function("isSupported") { () -> Bool in
      #if canImport(AlarmKit)
      if #available(iOS 26.0, *) { return true }
      #endif
      return false
    }

    AsyncFunction("getStatus") { () -> [String: Bool] in
      var authorized = false
      #if canImport(AlarmKit)
      if #available(iOS 26.0, *) {
        authorized = AlarmManager.shared.authorizationState == .authorized
      }
      #endif
      return ["authorized": authorized, "exact": true, "fullScreen": true]
    }

    AsyncFunction("requestAuthorization") { () async throws -> Bool in
      #if canImport(AlarmKit)
      if #available(iOS 26.0, *) {
        let manager = AlarmManager.shared
        switch manager.authorizationState {
        case .authorized: return true
        case .denied: return false
        default: return try await manager.requestAuthorization() == .authorized
        }
      }
      #endif
      return false
    }

    AsyncFunction("setAlarms") { (group: String, alarms: [AlarmInput]) async throws in
      #if canImport(AlarmKit)
      if #available(iOS 26.0, *) {
        Self.cancel(group: group)
        var ids: [String] = []
        for a in alarms {
          let days = a.weekdays.isEmpty ? Array(1...7) : a.weekdays
          let schedule = Alarm.Schedule.relative(.init(
            time: .init(hour: a.hour, minute: a.minute),
            repeats: .weekly(days.compactMap(Self.weekday))
          ))
          let id = try await Self.schedule(title: a.title, schedule: schedule)
          ids.append(id.uuidString)
        }
        UserDefaults.standard.set(ids, forKey: Self.key(group))
      }
      #endif
    }

    AsyncFunction("cancelGroup") { (group: String) in
      #if canImport(AlarmKit)
      if #available(iOS 26.0, *) { Self.cancel(group: group) }
      #endif
    }

    AsyncFunction("test") { (seconds: Int, title: String, body: String) async throws in
      #if canImport(AlarmKit)
      if #available(iOS 26.0, *) {
        let at = Date().addingTimeInterval(TimeInterval(max(1, seconds)))
        _ = try await Self.schedule(title: title, schedule: .fixed(at))
      }
      #endif
    }

    Function("openSettings") { (_: String) in
      DispatchQueue.main.async {
        if let url = URL(string: UIApplication.openSettingsURLString) {
          UIApplication.shared.open(url)
        }
      }
    }
  }

  private static func key(_ group: String) -> String { "kairos.alarms.\(group)" }

  #if canImport(AlarmKit)
  /// 1 = Sunday ... 7 = Saturday.
  @available(iOS 26.0, *)
  private static func weekday(_ n: Int) -> Locale.Weekday? {
    switch n {
    case 1: return .sunday
    case 2: return .monday
    case 3: return .tuesday
    case 4: return .wednesday
    case 5: return .thursday
    case 6: return .friday
    case 7: return .saturday
    default: return nil
    }
  }

  @available(iOS 26.0, *)
  private static func cancel(group: String) {
    let ids = UserDefaults.standard.stringArray(forKey: key(group)) ?? []
    for s in ids {
      if let id = UUID(uuidString: s) { try? AlarmManager.shared.cancel(id: id) }
    }
    UserDefaults.standard.removeObject(forKey: key(group))
  }

  @available(iOS 26.0, *)
  private static func schedule(title: String, schedule: Alarm.Schedule) async throws -> UUID {
    let text = LocalizedStringResource(stringLiteral: title)
    let alert: AlarmPresentation.Alert
    if #available(iOS 26.1, *) {
      alert = AlarmPresentation.Alert(title: text)
    } else {
      alert = AlarmPresentation.Alert(
        title: text,
        stopButton: AlarmButton(text: "Stop", textColor: .white, systemImageName: "stop.circle")
      )
    }
    let attributes = AlarmAttributes<KairosAlarmMetadata>(
      presentation: AlarmPresentation(alert: alert),
      tintColor: Color(red: 0.878, green: 0.722, blue: 0.314)
    )
    let id = UUID()
    _ = try await AlarmManager.shared.schedule(
      id: id,
      configuration: .alarm(schedule: schedule, attributes: attributes)
    )
    return id
  }
  #endif
}
