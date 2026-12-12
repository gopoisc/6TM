package sixtm;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Path2D.Double;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Icon;

final class Icons {
   static final Icon FOLDER = new Icon() {
      @Override
      public int getIconWidth() {
         return 24;
      }

      @Override
      public int getIconHeight() {
         return 16;
      }

      @Override
      public void paintIcon(Component var1, Graphics var2, int var3, int var4) {
         Graphics2D var5 = (Graphics2D)var2.create();
         sixtm.DiagramCanvas.hints(var5);
         var5.translate(var3 + 2, var4 + 1);
         Double var6 = new Double();
         var6.moveTo(0.0, 4.0);
         var6.quadTo(0.0, 0.5, 2.6, 0.5);
         var6.lineTo(7.6, 0.5);
         var6.lineTo(9.6, 2.5);
         var6.lineTo(9.6, 6.0);
         var6.lineTo(0.0, 6.0);
         var6.closePath();
         var5.setColor(new Color(255, 160, 0));
         var5.fill(var6);
         var5.setColor(new Color(253, 199, 42));
         var5.fill(new java.awt.geom.RoundRectangle2D.Double(0.0, 2.5, 19.0, 12.0, 4.4, 4.4));
         var5.dispose();
      }
   };

   private Icons() {
   }

   static Icon badge(final String var0, final Color var1, final Color var2) {
      return new Icon() {
         @Override
         public int getIconWidth() {
            return 24;
         }

         @Override
         public int getIconHeight() {
            return 16;
         }

         @Override
         public void paintIcon(Component var1x, Graphics var2x, int var3, int var4) {
            Graphics2D var5 = (Graphics2D)var2x.create();
            sixtm.DiagramCanvas.hints(var5);
            if (var1 != null) {
               var5.setColor(var1);
               var5.fill(new java.awt.geom.RoundRectangle2D.Double((double)var3, (double)(var4 + 1), 22.0, 14.0, 4.0, 4.0));
            }

            var5.setColor(var2);
            var5.setFont(new Font("Monospaced", 1, var0.length() > 2 ? 8 : 10));
            FontMetrics var6 = var5.getFontMetrics();
            var5.drawString(var0, (float)(var3 + 11) - (float)var6.stringWidth(var0) / 2.0F, (float)(var4 + 12));
            var5.dispose();
         }
      };
   }

   static Icon forKind(String var0, String var1) {
      Color var2 = sixtm.Theme.ink();
      switch (var0) {
         case "pkg":
            return FOLDER;
         case "dia":
            return badge(var1, sixtm.Theme.dark ? sixtm.Util.hex("#3d6fd6") : sixtm.Util.hex("#1f5fbf"), Color.WHITE);
         case "mx":
         case "tbl":
            return badge(var1, sixtm.Util.hex("#7b4fbf"), Color.WHITE);
         case "rel":
            return badge(var1, null, sixtm.Theme.link());
         default:
            return badge(var1, sixtm.Theme.badge(var0), var2);
      }
   }

   static Icon tool(final String var0) {
      return new Icon() {
         @Override
         public int getIconWidth() {
            return 18;
         }

         @Override
         public int getIconHeight() {
            return 18;
         }

         @Override
         public void paintIcon(Component var1, Graphics var2, int var3, int var4) {
            Graphics2D var5 = (Graphics2D)var2.create();
            sixtm.DiagramCanvas.hints(var5);
            var5.translate(var3, var4);
            var5.setColor(sixtm.Theme.palIcon());
            var5.setStroke(new BasicStroke(1.3F));
            String var6 = var0;
            switch (var6) {
               case "select":
                  Double var15 = new Double();
                  var15.moveTo(4.0, 2.0);
                  var15.lineTo(4.0, 15.0);
                  var15.lineTo(8.0, 11.0);
                  var15.lineTo(11.0, 17.0);
                  var15.lineTo(13.0, 16.0);
                  var15.lineTo(10.0, 10.0);
                  var15.lineTo(15.0, 10.0);
                  var15.closePath();
                  var5.draw(var15);
                  break;
               case "Actor":
                  var5.draw(new java.awt.geom.Ellipse2D.Double(6.4, 1.4, 5.2, 5.2));
                  Double var14 = new Double();
                  var14.moveTo(9.0, 7.0);
                  var14.lineTo(9.0, 13.0);
                  var14.moveTo(4.0, 9.0);
                  var14.lineTo(14.0, 9.0);
                  var14.moveTo(9.0, 13.0);
                  var14.lineTo(5.0, 17.0);
                  var14.moveTo(9.0, 13.0);
                  var14.lineTo(13.0, 17.0);
                  var5.draw(var14);
                  break;
               case "Block":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(2.0, 3.0, 14.0, 12.0));
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 7.0, 16.0, 7.0));
                  break;
               case "BlockExt":
                  var5.setStroke(new BasicStroke(1.3F, 0, 0, 10.0F, new float[]{2.0F, 1.5F}, 0.0F));
                  var5.draw(new java.awt.geom.Rectangle2D.Double(2.0, 3.0, 14.0, 12.0));
                  var5.setStroke(new BasicStroke(1.3F));
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 7.0, 16.0, 7.0));
                  break;
               case "UseCase":
                  var5.draw(new java.awt.geom.Ellipse2D.Double(1.5, 4.5, 15.0, 9.0));
                  break;
               case "Req":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(2.0, 2.0, 14.0, 14.0));
                  var5.draw(new java.awt.geom.Line2D.Double(4.0, 6.0, 14.0, 6.0));
                  var5.draw(new java.awt.geom.Line2D.Double(4.0, 9.0, 12.0, 9.0));
                  var5.draw(new java.awt.geom.Line2D.Double(4.0, 12.0, 13.0, 12.0));
                  break;
               case "assoc":
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 16.0, 16.0, 2.0));
                  break;
               case "dassoc":
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 16.0, 16.0, 2.0));
                  var5.draw(new java.awt.geom.Line2D.Double(10.0, 3.0, 16.0, 2.0));
                  var5.draw(new java.awt.geom.Line2D.Double(16.0, 2.0, 15.0, 9.0));
                  break;
               case "dep":
                  var5.setStroke(sixtm.DiagramCanvas.dash(1.3F));
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 16.0, 16.0, 2.0));
                  var5.setStroke(new BasicStroke(1.3F));
                  var5.draw(new java.awt.geom.Line2D.Double(10.0, 3.0, 16.0, 2.0));
                  var5.draw(new java.awt.geom.Line2D.Double(16.0, 2.0, 15.0, 9.0));
                  break;
               case "State":
                  var5.draw(new java.awt.geom.RoundRectangle2D.Double(1.5, 4.5, 15.0, 10.0, 6.0, 6.0));
                  break;
               case "Initial":
                  var5.fill(new java.awt.geom.Ellipse2D.Double(4.5, 4.5, 9.0, 9.0));
                  break;
               case "Final":
                  var5.draw(new java.awt.geom.Ellipse2D.Double(3.0, 3.0, 12.0, 12.0));
                  var5.fill(new java.awt.geom.Ellipse2D.Double(6.0, 6.0, 6.0, 6.0));
                  break;
               case "Choice":
                  Double var13 = new Double();
                  var13.moveTo(9.0, 2.0);
                  var13.lineTo(16.0, 9.0);
                  var13.lineTo(9.0, 16.0);
                  var13.lineTo(2.0, 9.0);
                  var13.closePath();
                  var5.draw(var13);
                  break;
               case "trans":
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 16.0, 16.0, 2.0));
                  var5.draw(new java.awt.geom.Line2D.Double(10.0, 3.0, 16.0, 2.0));
                  var5.draw(new java.awt.geom.Line2D.Double(16.0, 2.0, 15.0, 9.0));
                  break;
               case "Lifeline":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(3.0, 1.5, 12.0, 6.0));
                  var5.setStroke(sixtm.DiagramCanvas.dash(1.2F));
                  var5.draw(new java.awt.geom.Line2D.Double(9.0, 8.0, 9.0, 17.0));
                  break;
               case "msg":
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 9.0, 16.0, 9.0));
                  var5.draw(new java.awt.geom.Line2D.Double(11.0, 5.0, 16.0, 9.0));
                  var5.draw(new java.awt.geom.Line2D.Double(11.0, 13.0, 16.0, 9.0));
                  break;
               case "msgSync":
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 9.0, 14.0, 9.0));
                  Double var12 = new Double();
                  var12.moveTo(11.0, 5.0);
                  var12.lineTo(16.0, 9.0);
                  var12.lineTo(11.0, 13.0);
                  var12.closePath();
                  var5.fill(var12);
                  break;
               case "msgReply":
                  var5.setStroke(sixtm.DiagramCanvas.dash(1.2F));
                  var5.draw(new java.awt.geom.Line2D.Double(16.0, 9.0, 2.0, 9.0));
                  var5.setStroke(new BasicStroke(1.3F));
                  var5.draw(new java.awt.geom.Line2D.Double(7.0, 5.0, 2.0, 9.0));
                  var5.draw(new java.awt.geom.Line2D.Double(7.0, 13.0, 2.0, 9.0));
                  break;
               case "Comment":
                  Double var11 = new Double();
                  var11.moveTo(2.0, 2.0);
                  var11.lineTo(12.0, 2.0);
                  var11.lineTo(16.0, 6.0);
                  var11.lineTo(16.0, 16.0);
                  var11.lineTo(2.0, 16.0);
                  var11.closePath();
                  var5.draw(var11);
                  var5.draw(new java.awt.geom.Line2D.Double(5.0, 8.0, 13.0, 8.0));
                  var5.draw(new java.awt.geom.Line2D.Double(5.0, 11.0, 11.0, 11.0));
                  break;
               case "Note":
                  var5.setColor(new Color(240, 200, 80));
                  Double var10 = new Double();
                  var10.moveTo(2.0, 2.0);
                  var10.lineTo(12.0, 2.0);
                  var10.lineTo(16.0, 6.0);
                  var10.lineTo(16.0, 16.0);
                  var10.lineTo(2.0, 16.0);
                  var10.closePath();
                  var5.fill(var10);
                  var5.setColor(sixtm.Theme.palIcon());
                  var5.draw(var10);
                  break;
               case "anchor":
                  var5.setStroke(sixtm.DiagramCanvas.dash(1.2F));
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 16.0, 16.0, 2.0));
                  var5.fill(new java.awt.geom.Ellipse2D.Double(13.0, 0.0, 5.0, 5.0));
                  break;
               case "gen":
                  var5.draw(new java.awt.geom.Line2D.Double(9.0, 17.0, 9.0, 7.0));
                  Double var9 = new Double();
                  var9.moveTo(9.0, 1.5);
                  var9.lineTo(14.0, 8.0);
                  var9.lineTo(4.0, 8.0);
                  var9.closePath();
                  var5.draw(var9);
                  break;
               case "comp":
                  var5.draw(new java.awt.geom.Line2D.Double(2.0, 16.0, 11.0, 7.0));
                  Double var8 = new Double();
                  var8.moveTo(16.0, 2.0);
                  var8.lineTo(16.0, 7.0);
                  var8.lineTo(11.0, 7.0);
                  var8.lineTo(11.0, 2.0);
                  var8.closePath();
                  var5.fill(var8);
                  break;
               case "Package":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(2.0, 6.0, 14.0, 10.0));
                  var5.draw(new java.awt.geom.Rectangle2D.Double(2.0, 3.0, 6.0, 3.0));
                  break;
               case "Part":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(2.0, 3.0, 14.0, 12.0));
                  var5.draw(new java.awt.geom.Line2D.Double(5.0, 9.0, 13.0, 9.0));
                  break;
               case "Port":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(1.5, 3.0, 11.0, 12.0));
                  var5.fill(new java.awt.geom.Rectangle2D.Double(10.0, 6.5, 6.0, 5.0));
                  break;
               case "conn":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(1.0, 6.5, 5.0, 5.0));
                  var5.draw(new java.awt.geom.Rectangle2D.Double(12.0, 6.5, 5.0, 5.0));
                  var5.draw(new java.awt.geom.Line2D.Double(6.0, 9.0, 12.0, 9.0));
                  break;
               case "Action":
                  var5.draw(new java.awt.geom.RoundRectangle2D.Double(1.5, 4.0, 15.0, 10.0, 6.0, 6.0));
                  var5.draw(new java.awt.geom.Line2D.Double(12.0, 9.5, 12.0, 12.5));
                  break;
               case "FlowFinal":
                  var5.draw(new java.awt.geom.Ellipse2D.Double(3.0, 3.0, 12.0, 12.0));
                  var5.draw(new java.awt.geom.Line2D.Double(5.0, 5.0, 13.0, 13.0));
                  var5.draw(new java.awt.geom.Line2D.Double(13.0, 5.0, 5.0, 13.0));
                  break;
               case "Fork":
                  var5.fill(new java.awt.geom.Rectangle2D.Double(2.0, 7.5, 14.0, 3.0));
                  var5.draw(new java.awt.geom.Line2D.Double(5.0, 2.0, 5.0, 7.0));
                  var5.draw(new java.awt.geom.Line2D.Double(13.0, 11.0, 13.0, 16.0));
                  var5.draw(new java.awt.geom.Line2D.Double(5.0, 11.0, 5.0, 16.0));
                  break;
               case "Lane":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(1.5, 2.0, 15.0, 14.0));
                  var5.draw(new java.awt.geom.Line2D.Double(9.0, 2.0, 9.0, 16.0));
                  var5.draw(new java.awt.geom.Line2D.Double(1.5, 6.0, 16.5, 6.0));
                  break;
               case "oflow":
                  var5.draw(new java.awt.geom.Rectangle2D.Double(1.0, 6.5, 4.0, 4.0));
                  var5.draw(new java.awt.geom.Line2D.Double(5.0, 8.5, 16.0, 8.5));
                  var5.draw(new java.awt.geom.Line2D.Double(12.0, 5.0, 16.0, 8.5));
                  var5.draw(new java.awt.geom.Line2D.Double(12.0, 12.0, 16.0, 8.5));
            }

            var5.dispose();
         }
      };
   }

   static Icon fullScreen(final boolean var0) {
      return new Icon() {
         @Override
         public int getIconWidth() {
            return 16;
         }

         @Override
         public int getIconHeight() {
            return 16;
         }

         @Override
         public void paintIcon(Component var1, Graphics var2, int var3, int var4) {
            Graphics2D var5 = (Graphics2D)var2.create();
            sixtm.DiagramCanvas.hints(var5);
            var5.translate(var3, var4);
            var5.setColor(sixtm.Theme.palIcon());
            var5.setStroke(new BasicStroke(1.6F, 1, 1));
            double var6 = var0 ? 5.5 : 1.5;
            double var8 = var0 ? 1.5 : 5.5;
            double var10 = 14.5 - var6;
            double var12 = 14.5 - var8;
            Double var14 = new Double();
            var14.moveTo(var6, var8);
            var14.lineTo(var6, var6);
            var14.lineTo(var8, var6);
            var14.moveTo(var12, var6);
            var14.lineTo(var10, var6);
            var14.lineTo(var10, var8);
            var14.moveTo(var6, var12);
            var14.lineTo(var6, var10);
            var14.lineTo(var8, var10);
            var14.moveTo(var12, var10);
            var14.lineTo(var10, var10);
            var14.lineTo(var10, var12);
            var5.draw(var14);
            var5.dispose();
         }
      };
   }

   static BufferedImage appIcon(int var0) {
      BufferedImage var1 = new BufferedImage(var0, var0, 2);
      Graphics2D var2 = var1.createGraphics();
      sixtm.DiagramCanvas.hints(var2);
      double var3 = (double)var0 / 256.0;
      var2.setColor(sixtm.Util.hex("#1f5fbf"));
      var2.fill(
         new java.awt.geom.RoundRectangle2D.Double(8.0 * var3, 8.0 * var3, (double)var0 - 16.0 * var3, (double)var0 - 16.0 * var3, 88.0 * var3, 88.0 * var3)
      );
      var2.setColor(sixtm.Util.hex("#fffae2"));
      var2.fill(
         new java.awt.geom.RoundRectangle2D.Double(40.0 * var3, 58.0 * var3, (double)var0 - 80.0 * var3, (double)var0 - 116.0 * var3, 20.0 * var3, 20.0 * var3)
      );
      var2.setColor(sixtm.Util.hex("#8f7a50"));
      var2.setStroke(new BasicStroke((float)Math.max(1.0, 6.0 * var3)));
      var2.draw(
         new java.awt.geom.RoundRectangle2D.Double(40.0 * var3, 58.0 * var3, (double)var0 - 80.0 * var3, (double)var0 - 116.0 * var3, 20.0 * var3, 20.0 * var3)
      );
      var2.setColor(sixtm.Util.hex("#18202c"));
      var2.setFont(new Font("SansSerif", 1, (int)Math.max(6.0, 74.0 * var3)));
      FontMetrics var5 = var2.getFontMetrics();
      var2.drawString("6TM", (float)((double)(var0 - var5.stringWidth("6TM")) / 2.0), (float)((double)var0 / 2.0 + (double)var5.getAscent() / 2.8));
      var2.dispose();
      return var1;
   }

   static List<Image> appIcons() {
      ArrayList var0 = new ArrayList();

      for (int var4 : new int[]{16, 24, 32, 48, 64, 128, 256}) {
         var0.add(appIcon(var4));
      }

      return var0;
   }
}
