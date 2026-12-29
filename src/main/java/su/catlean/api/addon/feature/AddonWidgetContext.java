// deobf by pusia
package su.catlean.api.addon.feature;

public interface AddonWidgetContext {
   void drawSingleLine(String text);

   void drawSingleLinePlain(String text);

   void drawSingleLinePlainFit(String text);

   void drawSingleLineWithLeadingIcon(String icon, String text);

   void setBounds(float value, float value2);
}