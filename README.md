# Zakat Misr - Phase 2 (Java, Swing UI)

1.Right-click `Main.java` > Run 'Main.main()'  -> the GUI opens.

## Demo accounts
| Role        | E-mail               | Password  |
|-------------|----------------------|-----------|
| Admin       | admin@zakatmisr.org  | admin123  |
| Donor       | ahmed@mail.com       | pass1234  |
| Donor       | mona@mail.com        | secret99  |
| Volunteer   | sara@mail.com        | sara2026  |
| Volunteer   | layla@mail.com       | layla2026 |
| Beneficiary | fatma@mail.com       | fatma2026 |

New donors / volunteers / beneficiaries can register from the login screen.

## What each role can do
* **Donor** - donate (Zakat / Sadaqah / In-kind, anonymous, recurring) with a category and payment method
  (online card / bank cheque; in-kind goes to the warehouse), receipts, tax receipts, history, events (register, undo), profile.
* **Volunteer** - add skills, availability and preferences, apply for tasks, log hours, certificates, events, profile.
* **Beneficiary** - eligibility check, submit needs, aid received, confirm receipt of delivered aid, impact report
  (national ID masked), events, profile.
* **Admin** - full user CRUD, lookup-table CRUD (donation categories, skills), events (create / open / cancel /
  reminders now or scheduled / check-in / undo), volunteer tasks + matching + auto-staffing, distribute donations to needs,
  and an **Administration** tab: activate / deactivate users, change roles, approve / reject / deliver aid, reports.
* **Everyone** - user control panel (view / update profile, change password, delete account).

## Design patterns
| Pattern | Classes | Files | Client requirement |
|---|---|---|---|
| Singleton | `DatabaseManager` | `src/core/DatabaseManager.java` | - |
| Factory | `DonationFactory`, `Donation` + `ZakatDonation` / `SadaqahDonation` / `InKindDonation` | `src/donation/` | CR1 (`nisabVerified`) |
| Decorator | `DonationDecorator`, `RecurringDonation`, `AnonymousDonation` | `src/donation/` | CR2, CR3 |
| Observer | `Subject`, `Observer`, `SystemEvent`, `DonationService`, `EventService`, `NotificationObserver`, `AuditLogObserver` | `src/observer/`, `src/event/EventService.java` | CR5 (notifications) |
| Strategy | `CommunicationService`, `CommunicationStrategy`, `EmailStrategy`, `SMSStrategy`, `SocialMediaStrategy` | `src/communication/` | CR5 |
| Adapter (payments) | `PaymentProcessor`, `OnlineGatewayAdapter`, `ChequeAdapter`, `InKindAdapter` -> simulated `PaymobGateway`, `BankChequeSystem`, `WarehouseSystem` | `src/payment/`, `src/external/` | - |
| Adapter (messaging) | `SmsGateway`, `SocialMediaGateway`, `TwilioSmsAdapter`, `FacebookAdapter` -> simulated `TwilioSmsApi`, `FacebookGraphApi` | `src/communication/`, `src/external/` | CR5 |
| Template Method | `DocumentGenerator`, `DonationReceipt`, `TaxReceipt`, `VolunteerCertificate`, `ImpactReport` | `src/document/` | CR4 (tax receipt only for tax-deductible categories) |
| State | `AidDistribution`, `DistributionState`, `PendingState`, `ApprovedState`, `DeliveredState`, `ConfirmedState`, `CancelledState` | `src/beneficiary/` | - |
| Command | `Command`, `RegisterAttendeeCommand`, `CheckInCommand`, `SendReminderCommand`, `EventCommandInvoker` | `src/event/` | - |
| Iterator | `IterableCollection`, `Iterator`, `VolunteerCollection`, `SkillMatchIterator` | `src/iterator/`, `src/volunteer/` | CR7 (skills, availability, preferences) |
| Facade | `CharityFacade` | `src/core/CharityFacade.java` | - |
| Proxy | `IBeneficiaryService`, `BeneficiaryServiceProxy`, `BeneficiaryService` | `src/beneficiary/` | CR6 (eligibility, protected beneficiary data) |
| MVC | `*Controller`, `*View`, `AppFrame` | `src/presentation/` | CR8 (lookup tables managed by admins via `LookupService`) |

`src/external/` holds **simulated third-party systems** (not our code); the adapters translate their interfaces.
Facebook Page posts become real when `facebook.pageId` and `facebook.pageToken` are set in `live.properties` (never commit it).

Aid distribution life cycle (State): `PENDING -> APPROVED -> DELIVERED -> CONFIRMED`; only `PENDING` / `APPROVED`
can be `CANCELLED` (the money goes back to the donation). Any other transition is rejected.

## Self test
`SelfTest.java` runs headless checks of the business rules and every pattern - right-click it > Run, or:
```
javac --release 17 -d out $(find src -name "*.java")
java -cp out SelfTest
```
