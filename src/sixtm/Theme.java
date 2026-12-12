package sixtm;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import javax.swing.UIManager;

final class Theme {
   static boolean dark;

   private Theme() {
   }

   static void install(boolean var0) {
      dark = var0;
      UIManager.put("Component.arc", 6);
      UIManager.put("Button.arc", 6);
      UIManager.put("TextComponent.arc", 5);
      UIManager.put("ScrollBar.width", 12);
      UIManager.put("Tree.rowHeight", 22);
      UIManager.put("Table.showHorizontalLines", true);
      UIManager.put("Table.showVerticalLines", true);
      UIManager.put("TitlePane.unifiedBackground", true);
      UIManager.put("MenuItem.selectionType", "underline");
      if (var0) {
         FlatDarkLaf.setup();
      } else {
         FlatLightLaf.setup();
      }

      UIManager.put("Component.accentColor", accent());
      UIManager.put("Component.focusColor", accent());
   }

   static void apply(boolean var0) {
      install(var0);
      FlatLaf.updateUI();
   }

   static Color c(String var0) {
      return sixtm.Util.hex(var0);
   }

   static Color accent() {
      return dark ? c("#7ea6ff") : c("#1f5fbf");
   }

   static Color link() {
      return dark ? c("#8fb3ff") : c("#1f5fbf");
   }

   static Color bg() {
      return UIManager.getColor("Panel.background");
   }

   static Color panel() {
      Color var0 = UIManager.getColor("Tree.background");
      return var0 != null ? var0 : (dark ? c("#1f232a") : Color.WHITE);
   }

   static Color ink() {
      return dark ? c("#e4e8ef") : c("#18202c");
   }

   static Color muted() {
      return dark ? c("#9aa4b3") : c("#5d6878");
   }

   static Color line() {
      return dark ? c("#3a4250") : c("#d5dbe4");
   }

   static Color line2() {
      return dark ? c("#2c333e") : c("#eef1f5");
   }

   static Color hl() {
      return dark ? c("#ff8a3d") : c("#e8590c");
   }

   static Color tableBg() {
      return dark ? c("#1f232a") : Color.WHITE;
   }

   static Color tableHead() {
      return dark ? c("#2b313b") : c("#f0f0f0");
   }

   static Color grid() {
      return dark ? c("#454d5a") : c("#a8a8a8");
   }

   static Color select() {
      return dark ? c("#2a3a58") : c("#e8f1fd");
   }

   static Color meta() {
      return dark ? c("#8b94a3") : c("#808080");
   }

   static Color cfgBg() {
      return dark ? c("#2d2640") : c("#efe9f8");
   }

   static Color cfgLine() {
      return dark ? c("#9a7de0") : c("#7b4fbf");
   }

   static Color palBg() {
      return dark ? c("#253041") : c("#c4dbfb");
   }

   static Color palLine() {
      return dark ? c("#3c4c63") : c("#9fb3cc");
   }

   static Color palGrp1() {
      return dark ? c("#3a4a60") : c("#e4eefb");
   }

   static Color palGrp2() {
      return dark ? c("#2c3949") : c("#b3cbea");
   }

   static Color palText() {
      return dark ? c("#e4e8ef") : c("#111111");
   }

   static Color palOn() {
      return dark ? c("#6b5a2a") : c("#ffd98c");
   }

   static Color palOnLine() {
      return dark ? c("#c79a3e") : c("#d9a13b");
   }

   static Color palIcon() {
      return dark ? c("#c9d6ea") : c("#2a3a55");
   }

   static Color badge(String var0) {
      return switch (var0) {
         case "pkg" -> dark ? c("#5a4a1c") : c("#fff0c2");
         case "req" -> dark ? c("#24406b") : c("#dbe8fb");
         case "blk" -> dark ? c("#22324a") : c("#eaf1fb");
         case "uc" -> dark ? c("#24452a") : c("#dcefdc");
         case "st" -> dark ? c("#24382b") : c("#f0f6ee");
         case "act" -> dark ? c("#3b2e55") : c("#e7e0f3");
         case "note" -> dark ? c("#3a3d44") : c("#e7e7ea");
         default -> dark ? c("#333b47") : c("#e3e8ef");
      };
   }
}
