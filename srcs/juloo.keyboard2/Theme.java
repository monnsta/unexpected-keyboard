package juloo.keyboard2;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;

public class Theme
{
  // Key colors
  public final int colorKeyboard;
  public final int colorSuggestionsBackground;
  public final int colorSuggestionsLabel;
  public final int colorSuggestionsSecondaryLabel;
  public final Integer keyGradientStart;
  public final Integer keyGradientEnd;
  public final ThemePack customPack;
  public final android.graphics.Bitmap keyboardBackgroundImage;
  public final android.graphics.Bitmap keyBackgroundImage;
  public final Typeface labelFont;
  public final Typeface subLabelFont;
  public final Typeface specialFont;
  public final Typeface iconFont;
  public final int colorKey;
  public final int colorKeyActivated;
  public final int colorKeyAction;
  public final int colorKeySpaceBar;

  // Optional keyboard background gradient
  public final boolean hasKeyboardGradient;
  public final int keyboardGradientStart;
  public final int keyboardGradientEnd;

  // Label colors
  public final int lockedColor;
  public final int activatedColor;
  public final int pressedColor;
  public final int labelColor;
  public final int subLabelColor;
  public final int secondaryLabelColor;
  public final int greyedLabelColor;

  // Key borders
  public final float keyBorderRadius;
  public final float keyBorderWidth;
  public final float keyBorderWidthActivated;
  public final float keyBorderWidthAction;
  public final float keyBorderWidthSpaceBar;
  public final int keyBorderColorLeft;
  public final int keyBorderColorTop;
  public final int keyBorderColorRight;
  public final int keyBorderColorBottom;

  public final int colorNavBar;
  public final boolean isLightNavBar;
  public final int emojiButtonBackgroundColor;
  public final int emojiButtonTextColor;
  public final int emojiGridTextColor;
  public final int clipboardDividerColor;
  public final int clipboardDividerHeight;

  public Theme(Context context, AttributeSet attrs)
  {
    getKeyFont(context); // _key_font will be accessed
    Config config = Config.globalConfig();
    customPack = config == null ? null : ThemePack.load(context, config.themePack);
    labelFont = customPack == null ? null : customPack.labelFont;
    subLabelFont = customPack == null ? null : customPack.subLabelFont;
    specialFont = customPack == null ? null : customPack.specialFont;
    iconFont = customPack == null ? null : customPack.iconFont;
    keyboardBackgroundImage = customPack == null ? null : customPack.keyboardBackgroundImage;
    keyBackgroundImage = customPack == null ? null : customPack.keyBackgroundImage;
    keyGradientStart = customPack == null ? null : customPack.keyGradientStart;
    keyGradientEnd = customPack == null ? null : customPack.keyGradientEnd;
    TypedArray s = context.getTheme().obtainStyledAttributes(attrs, R.styleable.keyboard, 0, 0);
    hasKeyboardGradient = customPack != null
        && customPack.keyboardGradientStart != null
        && customPack.keyboardGradientEnd != null
        || s.hasValue(R.styleable.keyboard_keyboardGradientStart)
        && s.hasValue(R.styleable.keyboard_keyboardGradientEnd);
    keyboardGradientStart = customPack != null && customPack.keyboardGradientStart != null
        ? customPack.keyboardGradientStart
        : s.getColor(R.styleable.keyboard_keyboardGradientStart, 0);
    keyboardGradientEnd = customPack != null && customPack.keyboardGradientEnd != null
        ? customPack.keyboardGradientEnd
        : s.getColor(R.styleable.keyboard_keyboardGradientEnd, 0);
    colorKeyboard = customPack != null && customPack.keyboardBackground != null
        ? customPack.keyboardBackground
        : s.getColor(R.styleable.keyboard_colorKeyboard, 0);
    colorKey = customPack != null && customPack.keyBackgroundColor != null
        ? customPack.keyBackgroundColor
        : s.getColor(R.styleable.keyboard_colorKey, 0);
    colorKeyActivated = customPack != null && customPack.keyPressedBackground != null
        ? customPack.keyPressedBackground
        : s.getColor(R.styleable.keyboard_colorKeyActivated, 0);
    colorKeyAction = customPack != null && customPack.actionKeyBackground != null
        ? customPack.actionKeyBackground
        : s.getColor(R.styleable.keyboard_colorKeyAction, colorKey);
    colorKeySpaceBar = customPack != null && customPack.spacebarBackground != null
        ? customPack.spacebarBackground
        : s.getColor(R.styleable.keyboard_colorKeySpaceBar, colorKey);
    colorNavBar = customPack != null && customPack.navigationBarColor != null
        ? customPack.navigationBarColor
        : s.getColor(R.styleable.keyboard_navigationBarColor, colorKeyboard);
    isLightNavBar = customPack != null && customPack.lightNavigationBar != null
        ? customPack.lightNavigationBar.booleanValue()
        : s.getBoolean(R.styleable.keyboard_windowLightNavigationBar, false);
    labelColor = customPack != null && customPack.labelColor != null
        ? customPack.labelColor : s.getColor(R.styleable.keyboard_colorLabel, 0);
    activatedColor = customPack != null && customPack.activatedLabelColor != null
        ? customPack.activatedLabelColor
        : s.getColor(R.styleable.keyboard_colorLabelActivated, 0);
    pressedColor = customPack != null && customPack.pressedLabelColor != null
        ? customPack.pressedLabelColor
        : s.getColor(R.styleable.keyboard_colorLabelPressed, labelColor);
    lockedColor = customPack != null && customPack.lockedLabelColor != null
        ? customPack.lockedLabelColor
        : s.getColor(R.styleable.keyboard_colorLabelLocked, 0);
    subLabelColor = customPack != null && customPack.subLabelColor != null
        ? customPack.subLabelColor
        : s.getColor(R.styleable.keyboard_colorSubLabel, 0);
    float secondaryDimming = customPack != null && customPack.secondaryDimming != null
        ? customPack.secondaryDimming
        : s.getFloat(R.styleable.keyboard_secondaryDimming, 0.25f);
    float greyedDimming = customPack != null && customPack.greyedDimming != null
        ? customPack.greyedDimming
        : s.getFloat(R.styleable.keyboard_greyedDimming, 0.5f);
    secondaryLabelColor = customPack != null && customPack.secondaryLabelColor != null
        ? customPack.secondaryLabelColor : adjustLight(labelColor, secondaryDimming);
    greyedLabelColor = customPack != null && customPack.greyedLabelColor != null
        ? customPack.greyedLabelColor : adjustLight(labelColor, greyedDimming);
    float density = context.getResources().getDisplayMetrics().density;
    keyBorderRadius = customPack != null && customPack.borderRadiusDp != null
        ? customPack.borderRadiusDp * density
        : s.getDimension(R.styleable.keyboard_keyBorderRadius, 0);
    keyBorderWidth = customPack != null && customPack.borderWidthDp != null
        ? customPack.borderWidthDp * density
        : s.getDimension(R.styleable.keyboard_keyBorderWidth, 0);
    keyBorderWidthActivated = customPack != null && customPack.pressedBorderWidthDp != null
        ? customPack.pressedBorderWidthDp * density
        : s.getDimension(R.styleable.keyboard_keyBorderWidthActivated, 0);
    keyBorderWidthAction = customPack != null && customPack.actionBorderWidthDp != null
        ? customPack.actionBorderWidthDp * density
        : s.getDimension(R.styleable.keyboard_keyBorderWidthAction, 0);
    keyBorderWidthSpaceBar = customPack != null && customPack.spacebarBorderWidthDp != null
        ? customPack.spacebarBorderWidthDp * density
        : s.getDimension(R.styleable.keyboard_keyBorderWidthSpaceBar, 0);
    keyBorderColorLeft = customPack != null && customPack.borderLeftColor != null
        ? customPack.borderLeftColor
        : s.getColor(R.styleable.keyboard_keyBorderColorLeft, colorKey);
    keyBorderColorTop = customPack != null && customPack.borderTopColor != null
        ? customPack.borderTopColor
        : s.getColor(R.styleable.keyboard_keyBorderColorTop, colorKey);
    keyBorderColorRight = customPack != null && customPack.borderRightColor != null
        ? customPack.borderRightColor
        : s.getColor(R.styleable.keyboard_keyBorderColorRight, colorKey);
    keyBorderColorBottom = customPack != null && customPack.borderBottomColor != null
        ? customPack.borderBottomColor
        : s.getColor(R.styleable.keyboard_keyBorderColorBottom, colorKey);
    colorSuggestionsBackground = customPack != null && customPack.suggestionsBackground != null
        ? customPack.suggestionsBackground : colorKeyboard;
    colorSuggestionsLabel = customPack != null && customPack.suggestionsLabelColor != null
        ? customPack.suggestionsLabelColor : labelColor;
    colorSuggestionsSecondaryLabel =
        customPack != null && customPack.suggestionsSecondaryLabelColor != null
        ? customPack.suggestionsSecondaryLabelColor : subLabelColor;
    emojiButtonBackgroundColor = customPack != null && customPack.emojiButtonBackground != null
        ? customPack.emojiButtonBackground
        : s.getColor(R.styleable.keyboard_emoji_button_bg, colorKeyActivated);
    emojiButtonTextColor = customPack != null && customPack.emojiButtonText != null
        ? customPack.emojiButtonText
        : s.getColor(R.styleable.keyboard_emoji_key_text, labelColor);
    emojiGridTextColor = customPack != null && customPack.emojiGridText != null
        ? customPack.emojiGridText
        : s.getColor(R.styleable.keyboard_emoji_color, labelColor);
    clipboardDividerColor = customPack != null && customPack.clipboardDividerColor != null
        ? customPack.clipboardDividerColor
        : s.getColor(R.styleable.keyboard_clipboard_divider_color, colorKey);
    clipboardDividerHeight = customPack != null && customPack.clipboardDividerHeightDp != null
        ? Math.round(customPack.clipboardDividerHeightDp * density)
        : Math.round(s.getDimension(R.styleable.keyboard_clipboard_divider_height, 0));
    s.recycle();
  }

  public String iconFor(String label)
  {
    return customPack == null ? null : customPack.icons.get(label);
  }

  /** Interpolate the 'value' component toward its opposite by 'alpha'. */
  static int adjustLight(int color, float alpha)
  {
    float[] hsv = new float[3];
    Color.colorToHSV(color, hsv);
    float v = hsv[2];
    hsv[2] = alpha - (2 * alpha - 1) * v;
    return Color.HSVToColor(hsv);
  }

  Paint initIndicationPaint(Paint.Align align, Typeface font)
  {
    Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    paint.setTextAlign(align);
    if (font != null)
      paint.setTypeface(font);
    return (paint);
  }

  static Typeface _key_font = null;

  static public Typeface getKeyFont(Context context)
  {
    if (_key_font == null)
      _key_font = Typeface.createFromAsset(context.getAssets(), "special_font.ttf");
    return _key_font;
  }

  public static final class Computed
  {
    public final float vertical_margin;
    public final float horizontal_margin;
    public final float margin_top;
    public final float margin_left;
    public final float row_height;
    public final Paint keyboard_background_paint;
    public final Paint indication_paint;

    public final Key key;
    public final Key key_activated;
    public final Key key_action;
    public final Key key_space_bar;
    public final Key key_suggestion;

    public Computed(Theme theme, Config config, float keyWidth, KeyboardData layout)
    {
      // Make sure that the layout isn't higher than the screen. Take the
      // height of the candidates view into account.
      row_height = Math.min(config.keyboard_rows_height_pixels,
          (config.screenHeightPixels - config.keyboard_rows_height_pixels) / layout.keysHeight);
      vertical_margin = config.key_vertical_margin * row_height;
      horizontal_margin = config.key_horizontal_margin * keyWidth;
      // Add half of the key margin on the left and on the top as it's also
      // added on the right and on the bottom of every keys.
      margin_top = config.marginTop + vertical_margin / 2;
      margin_left = horizontal_margin / 2;
      keyboard_background_paint = init_keyboard_background_paint(theme, margin_top + row_height * layout.keysHeight + config.margin_bottom);
      key = new Key(theme, config, keyWidth, false, KeyboardData.Key.Role.Normal);
      key_action = new Key(theme, config, keyWidth, false, KeyboardData.Key.Role.Action);
      key_space_bar = new Key(theme, config, keyWidth, false, KeyboardData.Key.Role.Space_bar);
      key_activated = new Key(theme, config, keyWidth, true, KeyboardData.Key.Role.Normal);
      key_suggestion = new Key(theme, config, keyWidth, false, KeyboardData.Key.Role.Suggestion);
      indication_paint = init_label_paint(config, theme.subLabelFont);
      indication_paint.setColor(theme.subLabelColor);
    }

    static Paint init_keyboard_background_paint(Theme theme, float height)
    {
      if (!theme.hasKeyboardGradient)
        return null;

      Paint p = new Paint();
      p.setShader(new LinearGradient(
              0,
              0,
              0,
              height,
              theme.keyboardGradientStart,
              theme.keyboardGradientEnd,
              Shader.TileMode.CLAMP));
      return p;
    }

    public static final class Key
    {
      public final Paint bg_paint = new Paint();
      public final Paint border_left_paint;
      public final Paint border_top_paint;
      public final Paint border_right_paint;
      public final Paint border_bottom_paint;
      public final float border_width;
      public final float border_radius;
      final Paint _label_paint;
      final Paint _special_label_paint;
      final Paint _sublabel_paint;
      final Paint _special_sublabel_paint;
      final Paint _icon_label_paint;
      final Paint _icon_sublabel_paint;
      final int _label_alpha_bits;

      public Key(Theme theme, Config config, float keyWidth, boolean activated,
          KeyboardData.Key.Role role)
      {
        border_radius = config.borderConfig ? config.customBorderRadius * keyWidth : theme.keyBorderRadius;
        if (activated)
        {
          border_width = theme.keyBorderWidthActivated;
          bg_paint.setColor(theme.colorKeyActivated);
          bg_paint.setAlpha(config.keyActivatedOpacity);
        }
        else
        {
          int bg_opacity = config.keyOpacity;
          switch (role)
          {
            case Action:
              bg_paint.setColor(theme.colorKeyAction);
              border_width = theme.keyBorderWidthAction;
              break;
            case Space_bar:
              bg_paint.setColor(theme.colorKeySpaceBar);
              border_width = theme.keyBorderWidthSpaceBar;
              break;
            case Suggestion:
              bg_paint.setColor(0);
              border_width = 0;
              bg_opacity = 0;
              break;
            default:
              bg_paint.setColor(theme.colorKey);
              border_width = config.borderConfig ? config.customBorderLineWidth : theme.keyBorderWidth;
              break;
          }
          bg_paint.setAlpha(bg_opacity);
        }
        border_left_paint = init_border_paint(config, border_width, theme.keyBorderColorLeft);
        border_top_paint = init_border_paint(config, border_width, theme.keyBorderColorTop);
        border_right_paint = init_border_paint(config, border_width, theme.keyBorderColorRight);
        border_bottom_paint = init_border_paint(config, border_width, theme.keyBorderColorBottom);
        _label_paint = init_label_paint(config, theme.labelFont);
        _special_label_paint = init_label_paint(config,
            theme.specialFont == null ? _key_font : theme.specialFont);
        _sublabel_paint = init_label_paint(config, theme.subLabelFont);
        _special_sublabel_paint = init_label_paint(config,
            theme.specialFont == null ? _key_font : theme.specialFont);
        Typeface iconTypeface = theme.iconFont != null ? theme.iconFont
            : (theme.specialFont != null ? theme.specialFont : _key_font);
        _icon_label_paint = init_label_paint(config, iconTypeface);
        _icon_sublabel_paint = init_label_paint(config, iconTypeface);
        _label_alpha_bits = (config.labelBrightness & 0xFF) << 24;
      }

      public Paint label_paint(boolean special_font, boolean icon_font,
          int color, float text_size)
      {
        Paint p = icon_font ? _icon_label_paint
            : (special_font ? _special_label_paint : _label_paint);
        p.setColor((color & 0x00FFFFFF) | _label_alpha_bits);
        p.setTextSize(text_size);
        return p;
      }

      public Paint sublabel_paint(boolean special_font, boolean icon_font,
          int color, float text_size, Paint.Align align)
      {
        Paint p = icon_font ? _icon_sublabel_paint
            : (special_font ? _special_sublabel_paint : _sublabel_paint);
        p.setColor((color & 0x00FFFFFF) | _label_alpha_bits);
        p.setTextSize(text_size);
        p.setTextAlign(align);
        return p;
      }
    }

    static Paint init_border_paint(Config config, float border_width, int color)
    {
      Paint p = new Paint();
      p.setAlpha(config.keyOpacity);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(border_width);
      p.setColor(color);
      return p;
    }

    static Paint init_label_paint(Config config, Typeface font)
    {
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
      p.setTextAlign(Paint.Align.CENTER);
      if (font != null)
        p.setTypeface(font);
      return p;
    }
  }
}
