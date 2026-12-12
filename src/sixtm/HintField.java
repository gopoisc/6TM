package sixtm;

import javax.swing.JTextField;

final class HintField extends JTextField {
   HintField(String var1, int var2) {
      super(var2);
      this.setToolTipText(var1);
      this.putClientProperty("JTextField.placeholderText", var1);
      this.putClientProperty("JTextField.showClearButton", Boolean.valueOf(true));
   }
}
