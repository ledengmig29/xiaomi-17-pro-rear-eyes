package local.reareyes.offline;

// Run with the JDK: javac -d build/check src/Appearance.java tests/AppearanceCheck.java
//                     java -ea -cp build/check local.reareyes.offline.AppearanceCheck
public class AppearanceCheck {
    public static void main(String[] args) {
        assert Appearance.rearWindowBrightness(true, 75) == -1f;
        assert Appearance.rearWindowBrightness(false, 0) == .01f;
        assert Appearance.rearWindowBrightness(false, 65) == .65f;
        assert Appearance.rearWindowBrightness(false, 100) == 1f;
        assert Appearance.rearWindowBrightness(false, 150) == 1f;
        assert "#B060FF".equals(Appearance.hexColor("  #b060Ff  "));
        assert "#000000".equals(Appearance.hexColor("000000"));
        for (String bad : new String[]{null, "", "original", "123", "#11111g", "0xFFFFFF", "#FFFFFFFF"}) {
            assert Appearance.hexColor(bad) == null;
        }
        assert Appearance.Mood.fromId("unknown") == Appearance.Mood.CALM;
        assert Appearance.Mood.fromId(null) == Appearance.Mood.CALM;
        for (Appearance.Mood mood : Appearance.Mood.values()) {
            assert Appearance.Mood.fromId(mood.name()) == mood;
            assert mood.periodMs > 0;
        }
    }
}
