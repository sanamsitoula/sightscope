import 'package:flutter/material.dart';

import '../../../core/theme/app_colors.dart';
import '../../../core/theme/app_shapes.dart';
import '../../../core/theme/app_spacing.dart';
import '../../../core/theme/app_typography.dart';

/// Button hierarchy (Premium Button Design System).
enum AppButtonVariant {
  /// The single most important action on a screen. Strong fill, highest
  /// visual weight. Never place two of these side by side.
  primary,

  /// Supporting actions. Same height/shape/type system as primary, lower
  /// visual weight (tinted/outlined rather than filled).
  secondary,

  /// Low-priority actions. No container — text only, but never styled like
  /// a bare web hyperlink.
  tertiary,

  /// Delete/remove/reset/clear. Restrained emphasis, not an alarming
  /// saturated red fill — pair with a confirmation flow for anything
  /// irreversible.
  destructive,
}

enum AppButtonSize { standard, compact }

enum AppButtonIconPosition { leading, trailing }

/// The one button component every screen in the app should use — replaces
/// ad hoc `FilledButton`/`OutlinedButton`/`TextButton` call sites so every
/// button shares the same shape, height, typography, press feedback,
/// loading, and disabled language.
class AppButton extends StatefulWidget {
  const AppButton({
    super.key,
    required this.label,
    required this.onPressed,
    this.variant = AppButtonVariant.primary,
    this.size = AppButtonSize.standard,
    this.icon,
    this.iconPosition = AppButtonIconPosition.leading,
    this.fullWidth = false,
    this.loading = false,
  });

  final String label;

  /// Null (not just a no-op) puts the button in its disabled state.
  final VoidCallback? onPressed;
  final AppButtonVariant variant;
  final AppButtonSize size;
  final IconData? icon;
  final AppButtonIconPosition iconPosition;
  final bool fullWidth;

  /// Shows a compact spinner in place of the label without changing the
  /// button's width, and disables taps until it clears.
  final bool loading;

  @override
  State<AppButton> createState() => _AppButtonState();
}

class _AppButtonState extends State<AppButton> {
  bool _pressed = false;

  bool get _enabled => widget.onPressed != null && !widget.loading;

  @override
  Widget build(BuildContext context) {
    final _ButtonPalette palette = _paletteFor(widget.variant, enabled: _enabled);
    final double height = widget.size == AppButtonSize.standard ? 52 : 42;
    final double horizontalPadding = widget.variant == AppButtonVariant.tertiary
        ? AppSpacing.sm
        : (widget.size == AppButtonSize.standard ? 24 : 16);
    final ShapeBorder shape =
        widget.variant == AppButtonVariant.tertiary ? const StadiumBorder() : AppShapes.button;
    const double iconSize = 20;

    final Widget content = _AnimatedLabel(
      label: widget.label,
      icon: widget.icon,
      iconPosition: widget.iconPosition,
      iconSize: iconSize,
      textColor: palette.foreground,
      loading: widget.loading,
      textStyle: AppTypography.cardTitle.copyWith(
        color: palette.foreground,
        fontWeight: FontWeight.w600,
      ),
    );

    Widget button = Material(
      color: palette.background,
      shape: shape,
      child: InkWell(
        customBorder: shape,
        excludeFromSemantics: true,
        onTap: _enabled ? widget.onPressed : null,
        onHighlightChanged: (isHighlighted) {
          if (_pressed != isHighlighted) setState(() => _pressed = isHighlighted);
        },
        splashFactory: NoSplash.splashFactory,
        highlightColor: Colors.transparent,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 150),
          curve: Curves.easeOut,
          height: height,
          padding: EdgeInsets.symmetric(horizontal: horizontalPadding),
          alignment: Alignment.center,
          child: content,
        ),
      ),
    );

    button = AnimatedScale(
      scale: _pressed && _enabled ? 0.97 : 1.0,
      duration: const Duration(milliseconds: 120),
      curve: Curves.easeOut,
      child: AnimatedOpacity(
        opacity: _enabled || widget.loading ? 1.0 : 0.45,
        duration: const Duration(milliseconds: 150),
        child: button,
      ),
    );

    return Semantics(
      button: true,
      enabled: _enabled,
      label: widget.label,
      child: widget.fullWidth
          ? SizedBox(width: double.infinity, child: button)
          : IntrinsicWidth(child: button),
    );
  }

  _ButtonPalette _paletteFor(AppButtonVariant variant, {required bool enabled}) {
    switch (variant) {
      case AppButtonVariant.primary:
        return const _ButtonPalette(
          background: AppColors.deepSage,
          foreground: Colors.white,
        );
      case AppButtonVariant.secondary:
        return const _ButtonPalette(
          background: AppColors.softSage,
          foreground: AppColors.deepSage,
        );
      case AppButtonVariant.tertiary:
        return const _ButtonPalette(
          background: Colors.transparent,
          foreground: AppColors.deepSage,
        );
      case AppButtonVariant.destructive:
        return _ButtonPalette(
          background: AppColors.error.withValues(alpha: 0.10),
          foreground: AppColors.error,
        );
    }
  }
}

class _ButtonPalette {
  const _ButtonPalette({required this.background, required this.foreground});
  final Color background;
  final Color foreground;
}

class _AnimatedLabel extends StatelessWidget {
  const _AnimatedLabel({
    required this.label,
    required this.icon,
    required this.iconPosition,
    required this.iconSize,
    required this.textColor,
    required this.loading,
    required this.textStyle,
  });

  final String label;
  final IconData? icon;
  final AppButtonIconPosition iconPosition;
  final double iconSize;
  final Color textColor;
  final bool loading;
  final TextStyle textStyle;

  @override
  Widget build(BuildContext context) {
    final Widget labelRow = Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        if (icon != null && iconPosition == AppButtonIconPosition.leading) ...[
          Icon(icon, size: iconSize, color: textColor),
          const SizedBox(width: 10),
        ],
        Flexible(
          child: Text(
            label,
            style: textStyle,
            textAlign: TextAlign.center,
            overflow: TextOverflow.ellipsis,
          ),
        ),
        if (icon != null && iconPosition == AppButtonIconPosition.trailing) ...[
          const SizedBox(width: 10),
          Icon(icon, size: iconSize, color: textColor),
        ],
      ],
    );

    // Loading: keep the label's footprint (so the button never resizes)
    // but swap its visible content for a fixed-size spinner.
    return Stack(
      alignment: Alignment.center,
      children: [
        Visibility(
          visible: !loading,
          maintainSize: true,
          maintainAnimation: true,
          maintainState: true,
          child: labelRow,
        ),
        if (loading)
          SizedBox(
            width: 20,
            height: 20,
            child: CircularProgressIndicator(strokeWidth: 2.4, color: textColor),
          ),
      ],
    );
  }
}
