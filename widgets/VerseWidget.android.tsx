import { Column, Spacer, Text } from "@expo/ui/jetpack-compose";
import { background, fillMaxSize, paddingAll } from "@expo/ui/jetpack-compose/modifiers";
import { createWidget, type WidgetEnvironment } from "expo-widgets";

export type VerseWidgetProps = { reference: string; text: string };

// Runs inside the widget host, not the app: everything it uses must be
// declared inside the function (module-level values are not present there).
const VerseWidget = (props: VerseWidgetProps, env: WidgetEnvironment) => {
  "widget";
  const dark = env.colorScheme === "dark";
  const ink = dark ? "#F4F1EA" : "#1B1A21";
  const gold = dark ? "#E0B850" : "#8A6516";

  return (
    <Column
      verticalArrangement="spaceBetween"
      modifiers={[fillMaxSize(), background(dark ? "#0E0D13" : "#F7F5F0"), paddingAll(16)]}
    >
      <Text color={gold} style={{ fontSize: 10, fontWeight: "bold", letterSpacing: 1.5 }}>
        WORD FOR TODAY
      </Text>
      <Text color={ink} maxLines={4} style={{ fontSize: 15, fontWeight: "500" }}>
        {props.text}
      </Text>
      <Spacer />
      <Text color={gold} style={{ fontSize: 11, fontWeight: "600" }}>
        {props.reference}
      </Text>
    </Column>
  );
};

export default createWidget<VerseWidgetProps>("VerseWidget", VerseWidget, {
  reference: "Ecclesiastes 3:1",
  text: "To every thing there is a season, and a time to every purpose under the heaven.",
});
