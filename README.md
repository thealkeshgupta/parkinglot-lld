# Low-Level Design & Machine Coding Playbook: Parking Lot System

This repository documents my end-to-end engineering approach for designing and implementing scalable, extensible systems during machine coding rounds—demonstrated through a multi-floor **Parking Lot Management System**.

Instead of jumping straight into code, I follow a structured 6-phase workflow to align on scope, isolate changing requirements with design patterns, validate how the model maps to a relational schema, and keep the codebase clean, testable, and concurrency-safe.

---

## Phase 1: System Alignment & Scope Definition

Before listing features, I establish the boundaries of the system so I don't over-engineer or miss critical constraints:

* **System Type:** Am I modeling just the core domain entities, or building a full working software system? *(Target: Full working system).*
* **Persistence Layer:** Do I need a real database, or is in-memory storage sufficient? *(Target: In-memory repositories using standard collections, keeping the data layer abstracted so persistence can be plugged in later if needed).*
* **Interaction Mode:** How will the system be driven—REST APIs, an interactive CLI, or a driver class (`main` method)? *(Target: Clean entry-point driver / CLI for rapid testing).*

---

## Phase 2: Requirements Gathering & Clarification

I break down the problem into concrete functional requirements and validate edge cases upfront:

1. **Multi-Floor Hierarchy:** A parking lot contains multiple floors, and each floor manages multiple parking spots.
2. **Strict Spot-to-Vehicle Mapping:** Every parking spot supports exactly one vehicle type (e.g., bikes map to bike spots, cars to car spots, autos to auto spots).
3. **Dedicated Entry & Exit Gates:** Multiple entry and exit gates, each staffed by an operator (`User`) with tracked shift timings, with strict enforcement so vehicles cannot exit through an entry gate or vice versa.
4. **Pluggable Spot Allocation:** The system must support switching spot allocation algorithms dynamically (e.g., nearest available spot on regular days vs. least-occupied floor on peak days).
5. **Configurable Pricing Models:** Fee calculation must support multiple strategies (hourly, flat-rate, or peak/surge pricing) without modifying core billing logic.
6. **Entry Token Issuance:** Entering a gate generates a `Token` containing entry timestamp, assigned vehicle, assigned slot/floor, operator, and entry gate.
7. **Exit Billing & Deallocation:** Exiting generates a `Bill` linked to the `Token`, exit time, exit gate, calculated amount, and a list of associated payments.
8. **Multi-Mode Payments:** Supports split/multiple payments per bill (Cash, Online/UPI/Card) via external third-party payment gateways.

---

## Phase 3: Class Diagrams & Domain Modeling

To keep the architecture scannable, I break the domain model into two focused views: the **static parking structure** and the **transactional entry/exit flow**.

### 1. Parking Structure & Strategies

```mermaid
classDiagram
    class ParkingLot {
        -String name
        -List~Floor~ floors
        -List~Gate~ gates
        -FeeCalculationStrategy feeCalculationStrategy
        -SlotAssignmentStrategy slotAssignmentStrategy
        -ParkingLotStatus status
        -List~VehicleType~ allowedVehicles
    }

    class Floor {
        -String floorName
        -List~ParkingSpot~ spots
        -FloorStatus status
        +addSpot(ParkingSpot spot) void
        +getSpots() List~ParkingSpot~
    }

    class ParkingSpot {
        -String name
        -ParkingSpotStatus status
        -VehicleType vehicleType
        -Floor floor
        +getFloor() Floor
    }

    class Gate {
        -String name
        -GateType gateType
        -User operator
    }

    class User {
        -String name
        -LocalDateTime shiftStart
        -LocalDateTime shiftEnd
    }

    class SlotAssignmentStrategy {
        <<interface>>
        +assignSlot(ParkingLot lot, VehicleType type) ParkingSpot
    }

    class NearestSpotStrategy {
        +assignSlot(ParkingLot lot, VehicleType type) ParkingSpot
    }

    class LeastOccupiedFloorStrategy {
        +assignSlot(ParkingLot lot, VehicleType type) ParkingSpot
    }

    class FeeCalculationStrategy {
        <<interface>>
        +calculateFee(Token token) int
    }

    class HourlyRateStrategy {
        +calculateFee(Token token) int
    }

    class FlatRateStrategy {
        +calculateFee(Token token) int
    }

    SlotAssignmentStrategy <|.. NearestSpotStrategy
    SlotAssignmentStrategy <|.. LeastOccupiedFloorStrategy
    FeeCalculationStrategy <|.. HourlyRateStrategy
    FeeCalculationStrategy <|.. FlatRateStrategy

    ParkingLot --> SlotAssignmentStrategy
    ParkingLot --> FeeCalculationStrategy
    ParkingLot "1" *-- "floors 1..*" Floor
    ParkingLot "1" *-- "gates 1..*" Gate
    Floor "1 floor" *-- "spots 1..*" ParkingSpot
    Gate "1" --> "operator 1" User
```

> **Enums used:** `ParkingLotStatus` (`OPEN`, `CLOSED`), `FloorStatus` (`OPEN`, `CLOSED`, `UNDER_MAINTENANCE`), `ParkingSpotStatus` (`AVAILABLE`, `OCCUPIED`, `RESERVED`, `OUT_OF_SERVICE`), `GateType` (`ENTRY`, `EXIT`), `VehicleType` (`CAR`, `BIKE`, `AUTO`).

### 2. Entry, Exit & Billing Flow

```mermaid
classDiagram
    class Vehicle {
        -String plate
        -String owner
        -VehicleType vehicleType
    }

    class Token {
        -String tokenNumber
        -LocalDateTime entryTime
        -Vehicle assignedVehicle
        -ParkingSpot assignedSlot
        -Floor floor
        -User operator
        -Gate entryGate
    }

    class Bill {
        -String billNumber
        -Token token
        -LocalDateTime exitTime
        -int amount
        -Gate exitGate
        -List~Payment~ payments
    }

    class Payment {
        -String paymentId
        -PaymentStatus status
        -int amount
        -PaymentMode mode
        -String paidBy
    }

    class PaymentStatus {
        <<enumeration>>
        PENDING
        SUCCESS
        FAILED
    }

    class PaymentMode {
        <<enumeration>>
        CASH
        UPI
        CARD
    }

    Token "1" --> "1" Vehicle : assignedVehicle
    Bill "1" --> "1" Token : token
    Bill "1" o-- "payments 0..*" Payment
    Payment --> PaymentStatus
    Payment --> PaymentMode
```

### 3. Bidirectional Association: `Floor` and `ParkingSpot`

A single UML association with role names at both ends lets me navigate cleanly in either direction:

```mermaid
flowchart LR
    subgraph UML["UML: One Association, Role Names at Both Ends"]
        F["Floor<br/>floor.getSpots() → its spots"] -- "1 floor  ↔  spots 1..*" --- S["ParkingSpot<br/>spot.getFloor() → its floor"]
    end
```

At runtime, each `ParkingSpot` object holds a back-reference to its owning `Floor`:

```mermaid
flowchart LR
    subgraph Objects["Objects: Each Spot Points Back to Its Floor"]
        GF["Ground : Floor<br/>spots = [B1, B2, C1, ...]"] -- "spots" --> C1["C1 : ParkingSpot<br/>floor = Ground"]
        C1 -- "floor" --> GF
    end
```

* **Query:** *"Which floor is spot X on?"*
  * **Without `spot.floor`:** Scan every floor's spot list — up to **2,000 checks** (e.g., 10 floors × 200 spots).
  * **With `spot.floor`:** Direct lookup in **1 step** (`O(1)`), kept in sync inside `Floor.addSpot()`.
* **Rule of thumb:** `Floor -> spots` is always needed. Keep `Spot -> floor` whenever reverse lookups are frequent.

### 4. UPI Payments: Adapter over the Third-Party SDK

To keep external vendor quirks (different method names, amounts in paise, `"00"` response codes) isolated from core billing logic, I place an adapter behind my internal `PaymentGateway` interface:

```mermaid
classDiagram
    class PaymentService
    class PaymentGateway {
        <<interface>>
        +pay(...) PaymentStatus
    }
    class UpiPaymentGatewayAdapter
    class ThirdPartyUpiClient

    PaymentService --> PaymentGateway
    PaymentGateway <|.. UpiPaymentGatewayAdapter
    UpiPaymentGatewayAdapter --> ThirdPartyUpiClient
```

### Key Design Decisions
* **Shared Audit Base (`BaseEntity`):** All domain entities extend a `BaseEntity` class (`id`, `createdAt`, `updatedAt`) to avoid repeating primary key and audit metadata across models (omitted from the diagrams above for readability).
* **Composition (`1` to `1..*`):** `Floor` lifecycle is bound to `ParkingLot`, and `ParkingSpot` lifecycle is bound to `Floor`. Removing a lot or floor removes its child entities.
* **Gate & Operator Tracking:** Each `Gate` holds a single current `operator` (`User`) with `shiftStart` and `shiftEnd` timestamps (`LocalDateTime`) for auditability.
* **Immutable Entry Snapshot (`Token`):** Capturing `assignedVehicle`, `assignedSlot`, `floor`, `operator`, and `entryGate` on the `Token` simplifies exit lookup and billing.
* **Bill & Split Payments (`0..*`):** Modeling `List<Payment>` on `Bill` allows a bill to exist before payment completes (`0` payments), as well as supporting partial payments, retries after a failed transaction, or combined payment modes (e.g., cash + UPI).
* **`allowedVehicles` as `List<VehicleType>`:** Using an enum-backed list keeps the current scope simple and type-safe while enforcing strict spot-to-vehicle mapping. If dynamic vehicle categories or per-type pricing metadata are needed later, `VehicleType` can be refactored into a dedicated entity class.

---

## Phase 4: Extensibility via Design Patterns

To keep the codebase open for extension and closed for modification (OCP), I isolate volatile behaviors behind interfaces:

* **Strategy (`SlotAssignmentStrategy`):** Decouples *how* a spot is picked from the entry gate workflow (`NearestSpotStrategy`, `LeastOccupiedFloorStrategy`).
* **Strategy (`FeeCalculationStrategy`):** Decouples pricing rules from bill generation (`HourlyRateStrategy`, `FlatRateStrategy`).
* **Adapter (`PaymentGateway` / `UpiPaymentGatewayAdapter`):** Translates vendor-specific SDK contracts (`ThirdPartyUpiClient`) into internal domain types so switching payment providers never leaks into `PaymentService`.

---

## Phase 5: Relational Schema Design *(Reference Only)*

> **Note:** I am **not** implementing database persistence in this project—all runtime state lives in memory. I map out the relational schema purely as a conceptual check to verify that the domain model normalizes cleanly if a database is introduced later.

Matching the Phase 3 split, I divide the ER diagram into two readable views:

### 1. Parking Structure Schema

```mermaid
erDiagram
    parking_lots ||--|{ allowed_vehicles : "supports"
    parking_lots ||--|{ floors : "contains"
    parking_lots ||--|{ gates : "has"
    floors ||--|{ parking_spots : "contains"
    users ||--o{ gates : "operates"

    parking_lots {
        bigint id PK
        string name
        string status
        string slot_strategy
        string fee_strategy
    }

    allowed_vehicles {
        bigint parking_lot_id PK,FK
        string vehicle_type PK
    }

    floors {
        bigint id PK
        bigint parking_lot_id FK
        string floor_name
        string status
    }

    parking_spots {
        bigint id PK
        bigint floor_id FK
        string name
        string status
        string vehicle_type
    }

    gates {
        bigint id PK
        bigint parking_lot_id FK
        bigint operator_id FK
        string name
        string gate_type
    }

    users {
        bigint id PK
        string name
        datetime shift_start
        datetime shift_end
    }
```

### 2. Entry, Exit & Billing Schema

```mermaid
erDiagram
    vehicles ||--o{ tokens : "receives"
    tokens ||--o| bills : "generates"
    bills ||--o{ payments : "settled by"

    vehicles {
        bigint id PK
        string plate UK
        string owner
        string vehicle_type
    }

    tokens {
        bigint id PK
        string token_number UK
        datetime entry_time
        bigint vehicle_id FK
        bigint spot_id FK
        bigint floor_id FK
        bigint operator_id FK
        bigint entry_gate_id FK
    }

    bills {
        bigint id PK
        string bill_number UK
        bigint token_id FK,UK
        bigint exit_gate_id FK
        datetime exit_time
        int amount
    }

    payments {
        bigint id PK
        string payment_id UK
        bigint bill_id FK
        string status
        int amount
        string mode
        string paid_by
    }
```

> **Cross-schema references:** `tokens.spot_id` → `parking_spots.id`, `tokens.floor_id` → `floors.id`, `tokens.operator_id` → `users.id`, `tokens.entry_gate_id` → `gates.id`, and `bills.exit_gate_id` → `gates.id`.

### Key Schema Decisions
* **Composite Key on `allowed_vehicles`:** Because `ParkingLot` holds a `1 : M` list of enum values (`allowedVehicles`), modeling it as a separate table with a composite primary key `(parking_lot_id, vehicle_type)` prevents duplicate vehicle-type entries per lot without needing a surrogate ID.
* **Foreign Keys on the "Many" Side:** All `1 : M` relationships place the FK on the child table (`floors.parking_lot_id`, `parking_spots.floor_id`, `gates.parking_lot_id`, `payments.bill_id`).
* **Strategies & Enums as Columns:** Storing `status`, `vehicle_type`, `gate_type`, `slot_strategy`, and `fee_strategy` as string/enum columns keeps the schema lean for a fixed set of values; if dynamic rules or per-type metadata are ever needed, they can be promoted to lookup tables.
* **Snapshot Denormalization on `tokens`:** Even though `parking_spots` already references `floors`, keeping `floor_id` on `tokens` captures an immutable entry snapshot for fast reads without joining through `parking_spots`.
* **1:1 `tokens` ↔ `bills`:** Adding a unique constraint on `bills.token_id` guarantees a single parking session cannot be billed twice while allowing parked vehicles (`0` bills) to exist cleanly.

### 3. Situational Extension *(Not Implemented)*: Tracking Full Shift History

> **Out of Scope for This Application:** My current design assumes one `Gate` has one active `Operator` (`User`) at a time and does **not** track historical shift assignments. The schema below illustrates only how I would evolve the design if a future requirement asked to preserve full multi-year shift history.

**Scenario:** Over the years, a single `Gate` is operated by many different operators across shifts, and a single `Operator` works shifts at many different gates. That turns the `Gate`–`User` relationship into a **many-to-many (`M : N`)** relationship, resolved via a dedicated **`gate_shifts`** mapping table:

```mermaid
erDiagram
    gates ||--o{ gate_shifts : "1 : M"
    gate_shifts }o--|| users : "M : 1"

    gates {
        bigint id PK
        string name
        string gate_type
    }

    gate_shifts {
        bigint id PK
        bigint gate_id FK "UNIQUE(gate_id, shift_start)"
        bigint operator_id FK
        datetime shift_start "UNIQUE(gate_id, shift_start)"
        datetime shift_end
    }

    users {
        bigint id PK
        string name
    }
```

* **Why `(gate_id, operator_id)` cannot be the primary key:** The same operator will work the same gate across many different shifts over time. Instead, `gate_shifts` uses a surrogate `id` PK alongside a `UNIQUE (gate_id, shift_start)` constraint so two operators cannot start conflicting shifts at the exact same gate simultaneously.
* **Shift timestamps move off `users`:** Since shift timings belong to an assignment rather than a person permanently, `shift_start` and `shift_end` live on `gate_shifts`.
* **Current state vs. audit trail:** If fast live lookups are needed, `gates.operator_id` can still be kept to answer *"who is on duty right now?"*, while `gate_shifts` serves as the historical log.

---

## Phase 6: Code Architecture & Concurrency Hardening

Before writing the final implementation, I run a quick architectural sanity check:

1. **Avoid God Classes:** Keep strict separation of concerns across `controllers`, `services`, `repositories`, `models`, and `strategies`. `ParkingLot` should not directly handle payment processing or data access.
2. **In-Memory Data Abstraction:** Store state behind clean repository interfaces backed by Java collections (e.g., `HashMap` / `ConcurrentHashMap`) so the service layer stays decoupled from storage details.
3. **Concurrency & Race Conditions:** In a multi-gate environment, two vehicles can request a spot simultaneously. Spot allocation and status updates (`AVAILABLE` → `OCCUPIED`) must be thread-safe (using fine-grained locking per spot/floor or atomic state transitions) to prevent double-booking.
4. **Clean Error Handling:** Define explicit domain exceptions (e.g., `NoAvailableSpotException`, `InvalidGateException`, `PaymentFailedException`) rather than returning `null`.