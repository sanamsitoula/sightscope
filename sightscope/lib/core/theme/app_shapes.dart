import 'package:flutter/material.dart';

/// Shape system tokens (docs/brand.md §7). Soft but not playful.
///
/// Button shape rule (Premium Button Design System): standard buttons use
/// [radiusButton] (12–16px), not a pill — pills are reserved for tags,
/// filters, and segmented controls ([pill]). A small, intentional set of
/// radii, not one-off values per button.
@immutable
class AppShapes {
  const AppShapes._();

  static const double radiusSmall = 8;
  static const double radiusMedium = 14;
  static const double radiusLarge = 20;
  static const double radiusXl = 28;

  /// Standard button corner radius (12–16px range).
  static const double radiusButton = 14;

  /// Compact control corner radius (10–12px range).
  static const double radiusButtonCompact = 11;

  // Backwards-compatible aliases used by earlier call sites.
  static const double radiusXs = 4;
  static const double radiusSm = radiusSmall;
  static const double radiusMd = radiusMedium;
  static const double radiusLg = radiusLarge;

  static const RoundedRectangleBorder small = RoundedRectangleBorder(
    borderRadius: BorderRadius.all(Radius.circular(radiusSmall)),
  );

  static const RoundedRectangleBorder medium = RoundedRectangleBorder(
    borderRadius: BorderRadius.all(Radius.circular(radiusMedium)),
  );

  static const RoundedRectangleBorder large = RoundedRectangleBorder(
    borderRadius: BorderRadius.all(Radius.circular(radiusLarge)),
  );

  static const RoundedRectangleBorder extraLarge = RoundedRectangleBorder(
    borderRadius: BorderRadius.all(Radius.circular(radiusXl)),
  );

  static const RoundedRectangleBorder button = RoundedRectangleBorder(
    borderRadius: BorderRadius.all(Radius.circular(radiusButton)),
  );

  static const RoundedRectangleBorder buttonCompact = RoundedRectangleBorder(
    borderRadius: BorderRadius.all(Radius.circular(radiusButtonCompact)),
  );

  /// Pill shape — reserved for tags, filters, and segmented controls, not
  /// general buttons.
  static const StadiumBorder pill = StadiumBorder();
  static const StadiumBorder stadium = pill;
}
