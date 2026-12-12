package sixtm;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

final class WrapLayout extends FlowLayout {
   WrapLayout(int var1, int var2, int var3) {
      super(var1, var2, var3);
   }

   @Override
   public Dimension preferredLayoutSize(Container var1) {
      return this.size(var1, true);
   }

   @Override
   public Dimension minimumLayoutSize(Container var1) {
      Dimension var2 = this.size(var1, false);
      var2.width = var2.width - (this.getHgap() + 1);
      return var2;
   }

   private Dimension size(Container var1, boolean var2) {
      synchronized (var1.getTreeLock()) {
         int var4 = var1.getSize().width;
         Container var5 = var1;

         while (var5.getSize().width == 0 && var5.getParent() != null) {
            var5 = var5.getParent();
         }

         var4 = var5.getSize().width;
         if (var4 == 0) {
            var4 = Integer.MAX_VALUE;
         }

         int var6 = this.getHgap();
         int var7 = this.getVgap();
         Insets var8 = var1.getInsets();
         int var9 = var4 - (var8.left + var8.right + var6 * 2);
         Dimension var10 = new Dimension(0, 0);
         int var11 = 0;
         int var12 = 0;

         for (Component var16 : var1.getComponents()) {
            if (var16.isVisible()) {
               Dimension var17 = var2 ? var16.getPreferredSize() : var16.getMinimumSize();
               if (var11 + var17.width > var9) {
                  var10.width = Math.max(var10.width, var11);
                  var10.height += var12 + var7;
                  var11 = 0;
                  var12 = 0;
               }

               if (var11 != 0) {
                  var11 += var6;
               }

               var11 += var17.width;
               var12 = Math.max(var12, var17.height);
            }
         }

         var10.width = Math.max(var10.width, var11);
         var10.height += var12;
         var10.width = var10.width + var8.left + var8.right + var6 * 2;
         var10.height = var10.height + var8.top + var8.bottom + var7 * 2;
         if (SwingUtilities.getAncestorOfClass(JScrollPane.class, var1) != null && var1.isValid()) {
            var10.width -= var6 + 1;
         }

         return var10;
      }
   }
}
