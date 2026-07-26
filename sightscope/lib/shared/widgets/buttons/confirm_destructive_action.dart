import 'package:flutter/material.dart';

import '../../../core/theme/app_shapes.dart';
import '../../../core/theme/app_spacing.dart';
import '../../../core/theme/app_typography.dart';
import 'app_button.dart';

/// Confirmation flow for irreversible actions (delete/remove/reset/clear).
/// Returns true only if the user explicitly confirmed.
Future<bool> confirmDestructiveAction(
  BuildContext context, {
  required String title,
  required String body,
  String confirmLabel = 'Delete',
  String cancelLabel = 'Cancel',
}) async {
  final bool? result = await showDialog<bool>(
    context: context,
    builder: (context) => Dialog(
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(AppShapes.radiusLarge)),
      child: Padding(
        padding: const EdgeInsets.all(AppSpacing.lg),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(title, style: AppTypography.sectionTitle),
            AppSpacing.gapSm,
            Text(body, style: AppTypography.body),
            AppSpacing.gapLg,
            Row(
              mainAxisAlignment: MainAxisAlignment.end,
              children: [
                AppButton(
                  label: cancelLabel,
                  variant: AppButtonVariant.tertiary,
                  size: AppButtonSize.compact,
                  onPressed: () => Navigator.of(context).pop(false),
                ),
                AppSpacing.gapSm,
                AppButton(
                  label: confirmLabel,
                  variant: AppButtonVariant.destructive,
                  size: AppButtonSize.compact,
                  onPressed: () => Navigator.of(context).pop(true),
                ),
              ],
            ),
          ],
        ),
      ),
    ),
  );
  return result ?? false;
}
