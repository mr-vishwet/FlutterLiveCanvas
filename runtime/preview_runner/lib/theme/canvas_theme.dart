import 'package:flutter/material.dart';

/// Design tokens for Flutter Canvas
/// Based on design system from design.md
class CanvasTokens {
  // Spacing tokens (4px base unit)
  static const double space2 = 2.0;
  static const double space4 = 4.0;
  static const double space8 = 8.0;
  static const double space12 = 12.0;
  static const double space16 = 16.0;
  static const double space24 = 24.0;
  static const double space32 = 32.0;
  static const double space48 = 48.0;

  // Radius tokens
  static const double radius6 = 6.0;
  static const double radius8 = 8.0;
  static const double radius12 = 12.0;

  // Motion tokens (milliseconds)
  static const Duration motion120 = Duration(milliseconds: 120);
  static const Duration motion180 = Duration(milliseconds: 180);
  static const Duration motion220 = Duration(milliseconds: 220);

  // Control dimensions
  static const double controlHeightMin = 32.0;
  static const double panelHeaderHeight = 36.0;
  static const double canvasBorderWidth = 1.0;

  // Typography scale
  static const double fontSize12 = 12.0;
  static const double fontSize13 = 13.0;
  static const double fontSize14 = 14.0;
  static const double fontSize15 = 15.0;
  static const double fontSize16 = 16.0;
  static const double fontSize18 = 18.0;
  static const double fontSize20 = 20.0;
  static const double fontSize24 = 24.0;

  static const double lineHeight16 = 16.0;
  static const double lineHeight20 = 20.0;
  static const double lineHeight24 = 24.0;
  static const double lineHeight28 = 28.0;
  static const double lineHeight32 = 32.0;
}

/// Color system for Flutter Canvas (light theme)
class CanvasColors {
  // Background colors
  static const Color bgPrimary = Color(0xFFFFFFFF); // White
  static const Color bgSecondary = Color(0xFFF5F5F5); // Light gray
  static const Color bgTertiary = Color(0xFFEAEAEA); // Medium gray
  static const Color bgCard = Color(0xFFFAFAFA); // Off-white

  // Text colors
  static const Color textPrimary = Color(0xFF000000); // Black
  static const Color textSecondary = Color(0xFF666666); // Dark gray
  static const Color textTertiary = Color(0xFF999999); // Medium gray
  static const Color textDisabled = Color(0xFFCCCCCC); // Light gray

  // Border colors
  static const Color borderPrimary = Color(0xFFDDDDDD); // Subtle border
  static const Color borderSecondary = Color(0xFFE5E5E5); // Lighter border

  // Semantic colors
  static const Color success = Color(0xFF22C55E); // Green
  static const Color error = Color(0xFFEF4444); // Red
  static const Color warning = Color(0xFFFACC15); // Amber
  static const Color info = Color(0xFF3B82F6); // Blue

  // State colors
  static const Color hover = Color(0xFFF0F0F0);
  static const Color focus = Color(0xFF3B82F6);
  static const Color selected = Color(0xFFE0E7FF);
  static const Color disabled = Color(0xFFF5F5F5);
}

/// Typography system
class CanvasTypography {
  static const String fontFamilyDefault = 'Inter';
  static const String fontFamilyMono = 'JetBrainsMono';

  // Display styles (headings)
  static TextStyle displayLarge = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 32,
    fontWeight: FontWeight.w700,
    height: 1.2,
    color: CanvasColors.textPrimary,
  );

  static TextStyle displayMedium = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 24,
    fontWeight: FontWeight.w700,
    height: 1.3,
    color: CanvasColors.textPrimary,
  );

  static TextStyle displaySmall = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 20,
    fontWeight: FontWeight.w700,
    height: 1.4,
    color: CanvasColors.textPrimary,
  );

  // Heading styles
  static TextStyle headingLarge = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 18,
    fontWeight: FontWeight.w600,
    height: 1.4,
    color: CanvasColors.textPrimary,
  );

  static TextStyle headingSmall = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 16,
    fontWeight: FontWeight.w600,
    height: 1.5,
    color: CanvasColors.textPrimary,
  );

  // Body styles
  static TextStyle bodyLarge = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 16,
    fontWeight: FontWeight.w400,
    height: 1.5,
    color: CanvasColors.textPrimary,
  );

  static TextStyle bodyMedium = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 14,
    fontWeight: FontWeight.w400,
    height: 1.5,
    color: CanvasColors.textPrimary,
  );

  static TextStyle bodySmall = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 13,
    fontWeight: FontWeight.w400,
    height: 1.5,
    color: CanvasColors.textSecondary,
  );

  // Label styles
  static TextStyle labelLarge = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 14,
    fontWeight: FontWeight.w500,
    height: 1.4,
    color: CanvasColors.textPrimary,
  );

  static TextStyle labelMedium = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 12,
    fontWeight: FontWeight.w500,
    height: 1.4,
    color: CanvasColors.textSecondary,
  );

  static TextStyle labelSmall = const TextStyle(
    fontFamily: fontFamilyDefault,
    fontSize: 11,
    fontWeight: FontWeight.w500,
    height: 1.3,
    color: CanvasColors.textTertiary,
  );

  // Mono styles (for code, logs, diagnostics)
  static TextStyle monoLarge = const TextStyle(
    fontFamily: fontFamilyMono,
    fontSize: 14,
    fontWeight: FontWeight.w400,
    height: 1.6,
    color: CanvasColors.textPrimary,
  );

  static TextStyle monoSmall = const TextStyle(
    fontFamily: fontFamilyMono,
    fontSize: 12,
    fontWeight: FontWeight.w400,
    height: 1.6,
    color: CanvasColors.textSecondary,
  );
}

/// Theme data for Flutter Canvas
class CanvasTheme {
  static ThemeData get lightTheme {
    return ThemeData(
      useMaterial3: true,
      brightness: Brightness.light,
      scaffoldBackgroundColor: CanvasColors.bgPrimary,
      
      // Color scheme
      colorScheme: const ColorScheme.light(
        primary: CanvasColors.focus,
        surface: CanvasColors.bgPrimary,
        surfaceContainerHighest: CanvasColors.bgCard,
        error: CanvasColors.error,
        secondary: CanvasColors.info,
      ),

      // AppBar theme
      appBarTheme: AppBarTheme(
        backgroundColor: CanvasColors.bgSecondary,
        elevation: 0,
        centerTitle: false,
        titleTextStyle: CanvasTypography.headingLarge,
        toolbarHeight: CanvasTokens.panelHeaderHeight,
      ),

      // Button themes
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: CanvasColors.focus,
          foregroundColor: Colors.white,
          minimumSize: const Size(0, CanvasTokens.controlHeightMin),
          padding: const EdgeInsets.symmetric(
            horizontal: CanvasTokens.space12,
            vertical: CanvasTokens.space8,
          ),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(CanvasTokens.radius6),
          ),
        ),
      ),

      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          foregroundColor: CanvasColors.textPrimary,
          minimumSize: const Size(0, CanvasTokens.controlHeightMin),
          padding: const EdgeInsets.symmetric(
            horizontal: CanvasTokens.space12,
            vertical: CanvasTokens.space8,
          ),
          side: const BorderSide(
            color: CanvasColors.borderPrimary,
            width: 1,
          ),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(CanvasTokens.radius6),
          ),
        ),
      ),

      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(
          foregroundColor: CanvasColors.focus,
          minimumSize: const Size(0, CanvasTokens.controlHeightMin),
          padding: const EdgeInsets.symmetric(
            horizontal: CanvasTokens.space8,
            vertical: CanvasTokens.space8,
          ),
        ),
      ),

      // Input decoration theme
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: CanvasColors.bgSecondary,
        contentPadding: const EdgeInsets.symmetric(
          horizontal: CanvasTokens.space12,
          vertical: CanvasTokens.space8,
        ),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(CanvasTokens.radius6),
          borderSide: const BorderSide(color: CanvasColors.borderPrimary),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(CanvasTokens.radius6),
          borderSide: const BorderSide(color: CanvasColors.borderPrimary),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(CanvasTokens.radius6),
          borderSide: const BorderSide(
            color: CanvasColors.focus,
            width: 2,
          ),
        ),
        labelStyle: CanvasTypography.labelMedium,
        hintStyle: CanvasTypography.bodySmall,
      ),

      // Card theme
      cardTheme: CardThemeData(
        color: CanvasColors.bgCard,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(CanvasTokens.radius8),
          side: const BorderSide(
            color: CanvasColors.borderPrimary,
            width: 1,
          ),
        ),
        margin: const EdgeInsets.all(0),
      ),

      // Divider theme
      dividerTheme: const DividerThemeData(
        color: CanvasColors.borderSecondary,
        thickness: 1,
        space: 1,
      ),

      // Text theme
      textTheme: TextTheme(
        displayLarge: CanvasTypography.displayLarge,
        displayMedium: CanvasTypography.displayMedium,
        displaySmall: CanvasTypography.displaySmall,
        headlineLarge: CanvasTypography.headingLarge,
        headlineSmall: CanvasTypography.headingSmall,
        bodyLarge: CanvasTypography.bodyLarge,
        bodyMedium: CanvasTypography.bodyMedium,
        bodySmall: CanvasTypography.bodySmall,
        labelLarge: CanvasTypography.labelLarge,
        labelMedium: CanvasTypography.labelMedium,
        labelSmall: CanvasTypography.labelSmall,
      ),
    );
  }
}
