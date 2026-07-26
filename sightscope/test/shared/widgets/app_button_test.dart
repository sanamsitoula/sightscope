import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:sightscope/core/theme/app_theme.dart';
import 'package:sightscope/shared/widgets/buttons/app_button.dart';

Widget _harness(Widget child) => MaterialApp(theme: AppTheme.light(), home: Scaffold(body: Center(child: child)));

void main() {
  group('AppButton', () {
    testWidgets('renders its label and calls onPressed when tapped', (tester) async {
      int taps = 0;
      await tester.pumpWidget(_harness(AppButton(label: 'Start test', onPressed: () => taps++)));

      expect(find.text('Start test'), findsOneWidget);
      await tester.tap(find.byType(AppButton));
      await tester.pump();
      expect(taps, 1);
    });

    testWidgets('shows a dimmed, disabled visual state when onPressed is null', (tester) async {
      await tester.pumpWidget(const _DisabledButtonHarness());
      await tester.tap(find.byType(AppButton), warnIfMissed: false);
      await tester.pump();
      // No exception on tap, and it's visually dimmed (never fully faded out).
      final AnimatedOpacity opacity = tester.widget(find.byType(AnimatedOpacity));
      expect(opacity.opacity, lessThan(1.0));
      expect(opacity.opacity, greaterThan(0.2));
    });

    testWidgets('does not call onPressed while loading, and shows a spinner instead of the label', (tester) async {
      int taps = 0;
      await tester.pumpWidget(_harness(AppButton(
        label: 'Save',
        loading: true,
        onPressed: () => taps++,
      )));

      expect(find.byType(CircularProgressIndicator), findsOneWidget);
      await tester.tap(find.byType(AppButton), warnIfMissed: false);
      await tester.pump();
      expect(taps, 0);
    });

    testWidgets('keeps the same width whether loading or not (no layout jump)', (tester) async {
      await tester.pumpWidget(_harness(const AppButton(label: 'Continue', onPressed: _noop)));
      await tester.pumpAndSettle();
      final double idleWidth = tester.getSize(find.byType(AppButton)).width;

      await tester.pumpWidget(_harness(const AppButton(label: 'Continue', onPressed: _noop, loading: true)));
      // Not pumpAndSettle: CircularProgressIndicator animates indefinitely.
      await tester.pump(const Duration(milliseconds: 200));
      final double loadingWidth = tester.getSize(find.byType(AppButton)).width;

      expect(loadingWidth, idleWidth);
    });

    testWidgets('scales down while pressed and back up on release', (tester) async {
      await tester.pumpWidget(_harness(const AppButton(label: 'Confirm calibration', onPressed: _noop)));

      final Finder scaleFinder = find.byType(AnimatedScale);
      expect(tester.widget<AnimatedScale>(scaleFinder).scale, 1.0);

      final TestGesture gesture = await tester.startGesture(tester.getCenter(find.byType(AppButton)));
      await tester.pump(const Duration(milliseconds: 50));
      expect(tester.widget<AnimatedScale>(scaleFinder).scale, lessThan(1.0));

      await gesture.up();
      await tester.pumpAndSettle();
      expect(tester.widget<AnimatedScale>(scaleFinder).scale, 1.0);
    });

    testWidgets('is full width when fullWidth is true', (tester) async {
      await tester.pumpWidget(_harness(SizedBox(
        width: 300,
        child: const AppButton(label: 'Allow and continue', onPressed: _noop, fullWidth: true),
      )));
      expect(tester.getSize(find.byType(AppButton)).width, 300);
    });

    for (final variant in AppButtonVariant.values) {
      testWidgets('renders the $variant variant without error', (tester) async {
        await tester.pumpWidget(_harness(AppButton(label: 'Label', variant: variant, onPressed: _noop)));
        expect(find.text('Label'), findsOneWidget);
      });
    }
  });
}

void _noop() {}

class _DisabledButtonHarness extends StatelessWidget {
  const _DisabledButtonHarness();

  @override
  Widget build(BuildContext context) {
    return _harness(const AppButton(label: 'Disabled', onPressed: null));
  }
}
