# Estructura del Proyecto — Finanzas Personales

## Raíz y Módulos Gradle

```
Finanzas/
├── app/                        # :app — Ensamblado, navegación, WorkManager y notificaciones
├── core/
│   ├── domain/                 # :core:domain — Modelos, casos de uso y contrato de repositorio (Kotlin puro)
│   ├── data/                   # :core:data — Room, repositorio, mappers, backup JSON y módulos Hilt
│   └── ui/                     # :core:ui — Tema Material 3 y componentes Compose reutilizables
├── feature/
│   ├── home/                   # :feature:home — Resumen financiero y próximos pagos
│   ├── cards/                  # :feature:cards — Listado, detalle y alta/edición de tarjetas
│   ├── accounts/               # :feature:accounts — Listado, detalle y alta/edición de cuentas
│   ├── transactions/           # :feature:transactions — Movimientos unificados con búsqueda y filtros
│   ├── reports/                # :feature:reports — Reportes, proyecciones y métricas
│   └── settings/               # :feature:settings — Backup, mantenimiento y ajustes
├── gradle/
│   ├── libs.versions.toml      # Version Catalog centralizado
│   └── wrapper/
├── README.md
├── PROJECT_STRUCTURE.md
├── build.gradle.kts            # Configuración común de subproyectos
└── settings.gradle.kts         # Declaración de los 10 módulos
```

---

## Grafo de dependencias entre módulos

```
                  :app
    ┌───────┬───────┼───────┬───────────┐
    ▼       ▼       ▼       ▼           ▼
:feature:*  │   :core:data  :core:ui  :core:domain
 (6 mód.)   │       │          │        ▲
    │       │       └────┬─────┘        │
    └───────┴────────────┴──────────────┘
```

- **`:core:domain`** no depende de Android ni de ningún otro módulo (`org.jetbrains.kotlin.jvm`).
- **`:core:data`** implementa `FinanceRepository`, encapsula Room + Gson y expone los bindings de Hilt.
- **`:core:ui`** centraliza `FinanceTheme` y los diálogos/tarjetas compartidas entre features.
- **`:feature:*`** son módulos independientes entre sí; no dependen unos de otros y se conectan únicamente a través del grafo de navegación en `:app`.
- **`:feature:settings`** depende además de `:core:data` para utilizar `BackupService`.

---

## Árbol de código fuente por módulo

### `:app`
```
app/src/main/java/com/finanzas/personales/
├── ui/navigation/
│   ├── AppScaffold.kt               HorizontalPager (swipe entre 5 pestañas) + NavGraph
│   ├── NavGraph.kt                  Ruta "main" contiene el pager; detalles en stack
│   ├── BottomNavigationBar.kt       Barra inferior sincronizada con PagerState
│   └── Screen.kt                    Rutas selladas
├── di/
│   └── WorkManagerModule.kt         Programación periódica de recordatorios
├── work/
│   └── PaymentReminderWorker.kt     Worker diario de notificaciones
├── utils/
│   └── NotificationHelper.kt        Canales y notificaciones de recordatorio
├── FinanceApplication.kt
└── MainActivity.kt
```

### `:core:domain`
```
core/domain/src/
├── main/java/com/finanzas/personales/domain/
│   ├── models/
│   │   ├── CreditCard.kt                lastCutoffPayment, minimumPaymentPercentage
│   │   ├── Purchase.kt                  getInstallmentsDueInCutoff, getRemainingInstallments
│   │   ├── SavingsAccount.kt
│   │   ├── Expense.kt
│   │   ├── ExpenseCategory.kt
│   │   ├── Income.kt                    incluye IncomeCategory
│   │   ├── CardPayment.kt               paymentType: CAPITAL | MINIMUM_PAYMENT | MARK_AS_PAID
│   │   ├── PaymentType.kt
│   │   ├── PaymentDue.kt
│   │   ├── FinancialSummary.kt
│   │   ├── FinanceError.kt
│   │   ├── InstallmentDetail.kt         incluye CutoffPaymentBreakdown
│   │   └── Result.kt
│   ├── repository/
│   │   └── FinanceRepository.kt         Contrato principal de operaciones financieras
│   └── usecases/
│       ├── AddExpenseUseCase.kt
│       ├── AddIncomeUseCase.kt
│       ├── AddPaymentUseCase.kt
│       ├── AddPurchaseUseCase.kt
│       ├── CalculateCardPaymentUseCase.kt
│       ├── CalculateFinancialSummaryUseCase.kt
│       ├── CalculateMinimumPaymentUseCase.kt
│       └── GetUpcomingPaymentsUseCase.kt
└── test/java/com/finanzas/personales/domain/
    ├── models/                          PurchaseTest, PaymentDueTest, CreditCardTest
    └── usecases/                        CalculateCardPaymentUseCaseTest, GetUpcomingPaymentsUseCaseTest
```

### `:core:data`
```
core/data/
├── schemas/                             Esquemas JSON exportados por Room (v6+)
└── src/main/java/com/finanzas/personales/
    ├── data/
    │   ├── local/
    │   │   ├── dao/                     CreditCardDao, PurchaseDao, SavingsAccountDao,
    │   │   │                            ExpenseDao, IncomeDao, CardPaymentDao
    │   │   ├── entities/                CreditCardEntity, PurchaseEntity, SavingsAccountEntity,
    │   │   │                            ExpenseEntity, IncomeEntity, CardPaymentEntity
    │   │   └── database/                FinanceDatabase (v6), Migrations (1→6),
    │   │                                Converters, DatabaseCallback
    │   ├── mapper/
    │   │   └── Mappers.kt               Extensiones toDomain / toEntity
    │   ├── models/
    │   │   └── BackupData.kt            DTOs del formato de backup v2.0
    │   └── repository/
    │       ├── FinanceRepositoryImpl.kt Implementación completa con transacciones Room
    │       └── BackupService.kt         Exportación/importación JSON v2.0
    └── di/
        ├── DatabaseModule.kt            Provee FinanceDatabase y DAOs (migraciones 1→6)
        └── RepositoryModule.kt          Enlaza FinanceRepositoryImpl → FinanceRepository
```

### `:core:ui`
```
core/ui/src/main/java/com/finanzas/personales/ui/
├── components/
│   ├── AddExpenseDialog.kt
│   ├── AddIncomeDialog.kt
│   ├── AddPaymentDialog.kt
│   ├── AddPurchaseDialog.kt
│   ├── AddTransactionDialog.kt
│   ├── AnimatedListItem.kt
│   ├── ChartCard.kt
│   ├── CreditCardItem.kt
│   ├── FinancialSummaryCard.kt
│   ├── SavingsAccountItem.kt
│   └── TransactionItem.kt
└── theme/
    ├── Color.kt
    ├── Shape.kt
    ├── Theme.kt
    └── Type.kt
```

### `:feature:*`
- **`:feature:home`** → `HomeScreen.kt`, `HomeViewModel.kt`
- **`:feature:cards`** → `CreditCardsScreen.kt`, `CreditCardsViewModel.kt`, `CardDetailScreen.kt`, `CardDetailViewModel.kt`, `AddEditCardScreen.kt`, `AddEditCardViewModel.kt`
- **`:feature:accounts`** → `SavingsAccountsScreen.kt`, `SavingsAccountsViewModel.kt`, `AccountDetailScreen.kt`, `AccountDetailViewModel.kt`, `AddEditAccountScreen.kt`, `AddEditAccountViewModel.kt`
- **`:feature:transactions`** → `TransactionsScreen.kt`, `TransactionsViewModel.kt`, `TransactionUiModel.kt`
- **`:feature:reports`** → `ReportsScreen.kt`, `ReportsViewModel.kt`
- **`:feature:settings`** → `SettingsScreen.kt`, `SettingsViewModel.kt`

---

## Arquitectura

```
UI (:feature:* + :core:ui — Compose + ViewModel)
        ↓ StateFlow / collectAsState
Domain (:core:domain — UseCases + Models + Repository interface)
        ↓ suspend / Flow
Data (:core:data — RepositoryImpl → DAOs → Room)
```

- **Reactividad**: Los ViewModels observan `Flow`s de Room. Cualquier escritura en la BD actualiza automáticamente todas las pantallas suscritas.
- **Inyección**: Hilt provee DAOs, repositorio, casos de uso y WorkManager entre módulos.
- **Navegación**: 5 pestañas principales vía `HorizontalPager` (swipe habilitado) en `:app`. Las pantallas de detalle se apilan sobre el pager mediante `NavHost`.

---

## Modelo de ciclo de corte

```
Período anterior
    → Fecha de corte
    → Se guarda lastCutoffPayment (histórico, no cambia con compras nuevas)
    → lastCutoffDate = fecha del corte
    → pendingMinimumPayment = 0
    → Comienza nuevo período
        → Nuevas compras acumulan para el siguiente corte
        → Proyección calculada dinámicamente (no persistida)
        → Abonos a capital aplican al corte anterior (lastCutoffDate)
    → Pago mínimo registrado:
        → paidInstallments avanza según cuotas del corte pagado
        → lastCutoffPayment queda como referencia histórica
```

---

## Base de datos — esquema (v6)

### `credit_cards`
| Campo | Tipo | Descripción |
|---|---|---|
| `availableLimit` | REAL | Cupo libre actual |
| `pendingMinimumPayment` | REAL | Uso temporal para proyecciones |
| `lastCutoffDate` | INTEGER? | Timestamp del último corte pagado |
| `lastCutoffPayment` | REAL | Importe histórico del último corte |
| `minimumPaymentPercentage` | REAL | % banco (0.0–1.0) |

### `purchases`
| Campo | Tipo | Descripción |
|---|---|---|
| `paidInstallments` | INTEGER | Cuotas ya cobradas |

### `card_payments`
Historial de abonos: `amount`, `paymentType` (CAPITAL / MINIMUM_PAYMENT / MARK_AS_PAID), `cutoffDate`, `paymentDate`, `note`

---

## Backup (formato JSON v2.0)

Exporta el estado completo. Una restauración reconstruye exactamente el estado financiero sin recálculos manuales.

| Campo de backup | Campo en BD |
|---|---|
| `CreditCardBackup.lastCutoffPayment` | `credit_cards.lastCutoffPayment` |
| `CreditCardBackup.pendingMinimumPayment` | `credit_cards.pendingMinimumPayment` |
| `CreditCardBackup.lastCutoffDate` | `credit_cards.lastCutoffDate` |
| `CreditCardBackup.minimumPaymentPercentage` | `credit_cards.minimumPaymentPercentage` |
| `PurchaseBackup.paidInstallments` | `purchases.paidInstallments` |
| `IncomeBackup` | tabla `incomes` |
| `CardPaymentBackup` | tabla `card_payments` |

Compatibilidad: backups v1.0 se importan con `incomes` y `cardPayments` vacíos.
