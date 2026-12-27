# Calculator App

An Android calculator application written in Java with Material Design 3, exact `BigDecimal` arithmetic, persistent calculation history, a smooth draggable Top Sheet history panel, and light/dark/system themes.

## Screenshots

| Dark Mode | Light Mode | History Top Sheet | Settings |
| :---: | :---: | :---: | :---: |
| ![Dark Mode](docs/screenshots/main_dark.png) | ![Light Mode](docs/screenshots/main_light.png) | ![History Top Sheet](docs/screenshots/history_dark.png) | ![Settings](docs/screenshots/settings_dark.png) |

## Main Features

- **Exact `BigDecimal` engine** (`MathContext.DECIMAL128`) with Shunting-Yard parsing and RPN evaluation — no floating-point drift (`0.1 + 0.2 = 0.3`).
- **Smart parentheses `( )`** with implicit multiplication (`2(12+8)×3 = 120`, `(2+3)(4+5) = 45`).
- **Precedence-aware percentages** (`100+10% = 110`, `10×2+5% = 21`, `50%(20) = 10`).
- **Live result preview** and crisp `ViewOverlay` ghost transition when committing with `=`.
- **Calculation history** persisted with Room, grouped by date (`Today`, `Yesterday`, date), inside a `ViewDragHelper`-backed `TopSheetContainer`.
  - Tap a past calculation to reuse its result.
  - Clear all history with confirmation from the overflow menu.
  - Back button closes the history panel before exiting the app.
- **Clean 5×4 Material 3 keypad** with light, dark, and system default themes.
- **Keep screen on / allow screen sleep** toggle in Settings.
- **English and Spanish** localization.

## Project Structure

```text
app/src/main/java/com/eduar2tc/calculator/
├── CalculatorCoreManager.java       # Thread-safe singleton for CalculatorCore
├── core/                            # Pure Java math engine (no Android dependency)
│   ├── CalculatorCore.java
│   ├── ValidationException.java
│   ├── evaluator/                   # Tokenizer, Token, ShuntingYardParser, RPNEvaluator, ExpressionValidator, Operation
│   ├── formatter/                   # NumberFormatter, DecimalNumberFormatter
│   └── registry/                    # OperationRegistry, OperationFunction, BasicOperation, NumberFormatterRegistry
├── data/                            # Room database, DAO, entity, repository
├── models/                          # Calculation, HistoryUiItem
├── viewmodel/                       # CalculatorViewModel, CalculatorUiState, HistoryViewModel
├── adapters/                        # HistoryAdapter (ListAdapter + async DiffUtil)
├── ui/
│   ├── activities/                  # MainActivity, SettingsActivity
│   ├── controllers/                 # AnimationController, HistoryUIController, TextSizeController
│   ├── dialogs/                     # CustomDialog (theme picker, privacy policy)
│   ├── validators/                  # OperationValidator
│   └── widgets/                     # TopSheetContainer (ViewDragHelper + NestedScrollingParent3)
└── utils/                           # DecimalTextWatcher, InputFormat, PerformOperations, HistoryUtils, SharePrefs
```

## Installation

1. Clone the repository.
2. Open it in Android Studio (AGP 8.10, compileSdk/targetSdk 35, minSdk 24, Java 11).
3. Sync Gradle dependencies and build.
4. Run on an Android device or emulator.

## Running Tests

```bash
./gradlew testDebugUnitTest
```

Unit tests cover the `BigDecimal` core engine, parentheses & implicit multiplication, percentages, tokenizer, expression validator, and smart parenthesis insertion.

## Credits

Developed by [Eduar2TC](https://github.com/Eduar2TC).

---

For questions, suggestions, or bug reports, open an issue in the repository.
