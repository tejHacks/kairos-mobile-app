import { Spacer, Text, VStack } from "@expo/ui/swift-ui";
import { containerBackground, font, foregroundStyle, lineLimit, widgetURL } from "@expo/ui/swift-ui/modifiers";
import { createWidget, type WidgetEnvironment } from "expo-widgets";

export type VerseWidgetProps = { reference: string; text: string };

// Runs inside the widget extension, not the app: everything it uses must be
// declared inside the function (module-level values are not present there).
const VerseWidget = (props: VerseWidgetProps, env: WidgetEnvironment) => {
  "widget";
  const dark = env.colorScheme === "dark";
  const small = env.widgetFamily === "systemSmall";
  const ink = dark ? "#F4F1EA" : "#1B1A21";
  const gold = dark ? "#E0B850" : "#8A6516";

  return (
    <VStack
      alignment="leading"
      spacing={6}
      modifiers={[containerBackground(dark ? "#0E0D13" : "#F7F5F0", "widget"), widgetURL("kairos-dev-client://meditations")]}
    >
      <Text modifiers={[font({ size: 10, weight: "bold" }), foregroundStyle(gold)]}>WORD FOR TODAY</Text>
      <Text modifiers={[font({ size: small ? 14 : 16, weight: "medium" }), foregroundStyle(ink), lineLimit(small ? 5 : 4)]}>
        {props.text}
      </Text>
      <Spacer />
      <Text modifiers={[font({ size: 11, weight: "semibold" }), foregroundStyle(gold)]}>{props.reference}</Text>
    </VStack>
  );
};

export default createWidget<VerseWidgetProps>("VerseWidget", VerseWidget, {
  reference: "Ecclesiastes 3:1",
  text: "To every thing there is a season, and a time to every purpose under the heaven.",
});
