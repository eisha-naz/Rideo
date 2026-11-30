# Rideo - FAST-NUCES Smart Campus Ride-Sharing Platform

Rideo is a comprehensive JavaFX desktop application designed for FAST-NUCES students and faculty to offer and find shared rides, reserve seats, split travel costs, and build trust through ratings and reviews.

---

## 🎨 Theme & Signature UI
- **Velvet Purple & Burnished Gold** premium dark theme (`#7D52F4`, `#E4B44C`, `#0A0712`).
- **Signature "Dustbin Suction" Animation**: Items animate along a dynamic Bezier arc into an articulated vector dustbin with lid bounce, squish effect, and golden particle sparkles.
- **Micro-interactions**: Floating ambient orbs, card hover elevation, animated numeric counters, stagger entrance transitions, and custom toast notifications.

---

## 🚀 Key Features (All 18 Implemented)
1. **Authentication & RBAC**: Roles for Student/Faculty (`RIDER`), `DRIVER`, and `ADMIN`.
2. **Vehicle Management**: Multi-vehicle registry with make, model, license plate, color, and AC.
3. **Publish Rides**: Route hubs, departure time, seat availability, and travel cost calculation.
4. **Edit / Cancel Rides**: Driver ride lifecycle management with cascading state updates.
5. **Smart Ride Search**: Filters by origin, destination, time, and available capacity.
6. **Seat Requests**: Interactive passenger booking with fare preview and pickup points.
7. **Driver Approvals**: Driver booking request review with atomic seat reservation.
8. **Booking Tracking**: Visual status pipeline tracking request lifecycle.
9. **Cancellation Policies**: Strategy-based fee calculation (Flexible, Moderate, Strict).
10. **Cost Sharing**: Multiple cost models (Equal Split, Distance-Weighted, Fixed Seat).
11. **Travel Contribution Ledger**: JDBC-powered atomic transaction ledger with savings metrics.
12. **Passenger-to-Driver Reviews**: Star ratings, verified review tags, and comments.
13. **Driver-to-Passenger Reviews**: Bilateral trust and accountability scoring.
14. **Ride Discussion & Comments**: Ride-specific Q&A threads with deletion animation.
15. **Incident Reporting**: Safety reports, category classification, and severity tracking.
16. **Dispute Management**: Administrator dispute resolution and status tracking.
17. **Admin Governance**: Campus hub management, policy switches, and user moderation.
18. **Real-time Notifications**: In-app toast alerts and persistent notification inbox.

---

## 📐 Design Patterns Implemented
| Pattern | Implementation | Purpose |
| :--- | :--- | :--- |
| **State** | `RideState`, `BookingState` | Enforces valid lifecycle transitions (`REQUESTED`, `ACCEPTED`, `ONGOING`, `COMPLETED`, `CANCELLED`) |
| **Strategy** | `CostSharingStrategy`, `CancellationPolicyStrategy` | Dynamic pluggable fare calculation and cancellation fee policies |
| **Observer** | `RideEventBus`, `RideObserver`, `RideEvent` | Decoupled event notification bus for UI and database persistence |
| **Factory** | `EntityFactory` | Centralized validation and instantiation of users, rides, and vehicles |
| **Singleton** | `HibernateUtil`, `ServiceRegistry`, `RideEventBus` | Thread-safe, single-instance database connection and service providers |

---

## 💾 Architecture & Technologies
- **Java 17** (LTS) & **JavaFX 21**
- **Hibernate 6.4 ORM** & **SQLite 3.45** (`~/.rideo/rideo.db`)
- **Parameterized JDBC** (`JdbcLedgerDao`) with explicit `setAutoCommit(false)`, `commit()`, and `rollback()`
- **Java Object Serialization** (`TripReceipt`, `WeeklySummary`, `UserSettings` serialized to `~/.rideo/data/`)
- **JUnit 5 & JaCoCo**: 72 automated unit & integration tests covering core business logic and state transitions

---

## 🛠️ How to Run

### Prerequisites
- JDK 17+ (or JDK 21)
- Apache Maven 3.8+

### Compile & Run
```bash
# Run unit tests
mvn test

# Launch the JavaFX application
mvn javafx:run
```

### Demo Accounts (Pre-seeded)
- **Admin**: `admin@nu.edu.pk` / `admin123`
- **Driver**: `ali.raza@lhr.nu.edu.pk` / `driver123`
- **Rider**: `zainab.amer@lhr.nu.edu.pk` / `rider123`
*(Quick-fill demo buttons are also provided on the login screen)*
