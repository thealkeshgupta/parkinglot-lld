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
2. **Strict Spot-to-Vehicle Mapping:** Every parking spot supports exactly one vehicle type (e.g., two-wheelers, three-wheelers, and four-wheelers map to their respective spots).
3. **Dedicated Entry & Exit Gates:** Multiple entry and exit gates, each staffed by an operator (`Operator`) with tracked shift timings, with strict enforcement so vehicles cannot exit through an entry gate or vice versa.
4. **Pluggable Spot Allocation:** The system must support switching spot allocation algorithms dynamically (e.g., nearest available spot on regular days vs. least-occupied floor on peak days).
5. **Configurable Pricing Models:** Fee calculation supports multiple strategies (hourly vehicle-type pricing and fixed vehicle-type pricing) without modifying core billing logic.
6. **Entry Token Issuance:** Entering a gate generates a `Token` containing entry timestamp, assigned vehicle, assigned spot/floor, operator, and entry gate.
7. **Exit Billing & Spot Release:** Exiting through an exit gate generates a `Bill` linked to the `Token`, exit time, exit gate, operator, calculated amount, and bill status. The assigned parking spot is released when the bill is generated.
8. **Single Bill Per Token:** The system prevents duplicate billing for the same parking token.

---

## Phase 3: Class Diagrams & Domain Modeling

To keep the architecture scannable, I break the domain model into two focused views: the **static parking structure** and the **transactional entry/exit flow**.

### 1. Parking Structure & Strategies

```mermaid
classDiagram
    class ParkingLot {
        -List~Floor~ floors
        -List~Gate~ gates
        -ParkingLotStatus parkingLotStatus
        -List~VehicleType~ allowedVehicleTypes
        -FeeCalculationStrategy feeCalculationStrategy
        -SpotAssignmentStrategy spotAssignmentStrategy
    }

    class Floor {
        -String floorName
        -List~ParkingSpot~ parkingSpots
        -FloorStatus floorStatus
        +getParkingSpots() List~ParkingSpot~
    }

    class ParkingSpot {
        -String spotNumber
        -ParkingSpotStatus parkingSpotStatus
        -VehicleType vehicleType
        -Floor floor
        +getFloor() Floor
    }

    class Gate {
        -String gateName
        -GateType gateType
        -Operator operator
        -GateStatus gateStatus
    }

    class Operator {
        -String employeeName
        -String email
        -Date shiftStart
        -Date shiftEnd
    }

    class SpotAssignmentStrategy {
        <<interface>>
        +assignSpot(List~ParkingSpot~ spots, VehicleType type) Optional~ParkingSpot~
    }

    class NearestSpotStrategy {
        +assignSpot(List~ParkingSpot~ spots, VehicleType type) Optional~ParkingSpot~
    }


    class FeeCalculationStrategy {
        <<interface>>
        +calculateFee(Token token, Date exitTime) double
    }

    class HourlyVehicleTypeFeeStrategy {
        +calculateFee(Token token, Date exitTime) double
    }

    class FixedVehicleTypeFeeStrategy {
        +calculateFee(Token token, Date exitTime) double
    }

    SpotAssignmentStrategy <|.. NearestSpotStrategy
    FeeCalculationStrategy <|.. HourlyVehicleTypeFeeStrategy
    FeeCalculationStrategy <|.. FixedVehicleTypeFeeStrategy

    ParkingLot --> SpotAssignmentStrategy
    ParkingLot --> FeeCalculationStrategy
    ParkingLot "1" *-- "floors 1..*" Floor
    ParkingLot "1" *-- "gates 1..*" Gate
    Floor "1 floor" *-- "parkingSpots 1..*" ParkingSpot
    Gate "1" --> "operator 1" Operator
```

> **Enums used:** `ParkingLotStatus` (`OPEN`, `CLOSED`, `UNDER_MAINTENANCE`), `FloorStatus` (`OPEN`, `CLOSED`, `UNDER_MAINTENANCE`), `ParkingSpotStatus` (`EMPTY`, `OCCUPIED`, `UNDER_MAINTENANCE`), `GateType` (`ENTRY`, `EXIT`), `GateStatus` (`OPEN`, `CLOSED`, `UNDER_MAINTENANCE`), `VehicleType` (`TWO_WHEELER`, `THREE_WHEELER`, `FOUR_WHEELER`), `BillStatus` (`GENERATED`, `PAID`), `PaymentStatus` (`SUCCESS`, `FAILED`, `PENDING`), `PaymentMode` (`CASH`, `UPI`, `ONLINE`).

> **Implementation notes:** `NearestSpotStrategy` selects the first empty spot on an open floor for the requested vehicle type. `HourlyVehicleTypeFeeStrategy` and `FixedVehicleTypeFeeStrategy` calculate exit fees based on the token and exit time.

### 2. Entry, Exit & Billing Flow

```mermaid
classDiagram
    class Vehicle {
        -String ownerName
        -String vehicleNumber
        -VehicleType vehicleType
    }

    class Token {
        -String tokenNumber
        -Date entryTime
        -Vehicle vehicle
        -ParkingSpot assignedSpot
        -Floor parkingFloor
        -Operator operator
        -Gate entryGate
    }

    class Bill {
        -String billNumber
        -Token token
        -Date exitTime
        -double amount
        -Gate exitGate
        -Operator operator
        -BillStatus billStatus
        -List~Payment~ payments
    }

    class Payment {
        -PaymentMode paymentMode
        -PaymentStatus paymentStatus
        -String referenceNumber
        -Date time
        -double amount
    }

    class BillStatus {
        <<enumeration>>
        GENERATED
        PAID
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
        ONLINE
    }

    Token "1" --> "1" Vehicle : vehicle
    Bill "1" --> "1" Token : token
    Bill "1" --> "1" Operator : operator
    Bill "1" o-- "payments 0..*" Payment
    Bill --> BillStatus
    Payment --> PaymentStatus
    Payment --> PaymentMode
```

> **Implementation notes:** `Token` captures the entry snapshot (vehicle, assigned spot, floor, entry gate, operator). `Bill` captures the exit snapshot (token, exit time, exit gate, operator, amount, status, payments).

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
  * **With `spot.floor`:** Direct lookup in **1 step** (`O(1)`). The spot keeps a back-reference to its floor, and the floor holds its spot list.
* **Rule of thumb:** `Floor -> spots` is always needed. Keep `Spot -> floor` whenever reverse lookups are frequent.

### 4. Implemented Flow: Token Issuance and Billing

The code separates concerns across `Client` (driver), `controller`, `dto.request`/`dto.response`, `service`, `repository`, `model`, and `strategy`:

```mermaid
flowchart LR
    C["Client"] --> TC["TokenController.issueToken(IssueTicketRequestDTO)"]
    TC --> TS["TokenService.issueToken"]
    TS --> GR["GateRepository.findById"]
    TS --> SAS["SpotAssignmentStrategy.assignSpot"]
    TS --> SPR["ParkingSpotRepository / VehicleRepository / TokenRepository"]
    TS --> TDR["IssueTicketResponseDTO"]

    C --> BC["BillController.generateBill(IssueBillRequestDTO)"]
    BC --> BS["BillService.generateBill"]
    BS --> TKR["TokenRepository.findByTokenNumber"]
    BS --> FCS["FeeCalculationStrategy.calculateFee"]
    BS --> BR["BillRepository / ParkingSpotRepository"]
    BS --> BDR["IssueBillResponseDTO"]
```

* **Token validation:** Reject missing vehicle number, vehicle type, or gate name.
* **Entry gate checks:** Look up the gate by the ID parsed from `gateName`; require `GateType.ENTRY` and `GateStatus.OPEN`.
* **Spot allocation:** `NearestSpotStrategy` picks the first `EMPTY` spot on an `OPEN` floor matching the requested `VehicleType`, then marks it `OCCUPIED`.
* **Token issuance:** Save the `Vehicle`, generate a UUID `tokenNumber` with the current `Date` as `entryTime`, and persist the `Token` snapshot (spot, floor, entry gate, operator).
* **Bill validation:** Reject missing token number or gate name, require an existing token, require `GateType.EXIT`, and require the exit gate to be `OPEN`.
* **Single-bill guard:** A per-token lock prevents duplicate bills for the same token.
* **Fee calculation:** `BillService` passes the token and exit time to the configured `FeeCalculationStrategy` (`HourlyVehicleTypeFeeStrategy` or `FixedVehicleTypeFeeStrategy`).
* **Bill generation:** Save the `Bill` with a UUID bill number, exit time, amount, exit gate, operator, and `GENERATED` status, then mark the assigned spot `EMPTY`.
* **In-memory storage:** `InMemoryRepository<T extends BaseEntity>` assigns `id`, `createdAt`, and `updatedAt` automatically via `save()`, and exposes `findById()` / `findAll()`.

### Key Design Decisions
* **Shared Audit Base (`BaseEntity`):** All domain entities extend a `BaseEntity` class (`Integer id`, `Date createdAt`, `Date updatedAt`) to avoid repeating primary key and audit metadata across models (omitted from the diagrams above for readability).
* **Composition (`1` to `1..*`):** `Floor` lifecycle is bound to `ParkingLot`, and `ParkingSpot` lifecycle is bound to `Floor`.
* **Gate & Operator Tracking:** Each `Gate` holds a current `operator` (`Operator`, with `employeeName`, `email`) and `shiftStart`/`shiftEnd` timestamps (`Date`) for auditability.
* **Entry Snapshot (`Token`):** Capturing `vehicle`, `assignedSpot`, `parkingFloor`, `operator`, and `entryGate` on the `Token` when issued simplifies exit lookup and billing.
* **Bill Snapshot (`Bill`):** Capturing `token`, `exitTime`, `exitGate`, `operator`, `amount`, and `billStatus` on the `Bill` preserves the exit record independently of later spot or gate changes.
* **Single Bill Per Token:** Billing checks for an existing bill for the token and uses a per-token lock to prevent duplicate bill generation.

---

## Phase 4: Extensibility via Design Patterns

To keep the codebase open for extension and closed for modification (OCP), I isolate volatile behaviors behind interfaces:

* **Strategy (`SpotAssignmentStrategy`):** Decouples *how* a spot is picked from the entry gate workflow via `Optional<ParkingSpot> assignSpot(List<ParkingSpot> spots, VehicleType type)`. `NearestSpotStrategy` selects the first available matching spot on an open floor.
* **Strategy (`FeeCalculationStrategy`):** Decouples pricing rules from bill generation via `double calculateFee(Token token, Date exitTime)`. `HourlyVehicleTypeFeeStrategy` applies a base fare plus vehicle-type hourly pricing, and `FixedVehicleTypeFeeStrategy` applies a fixed vehicle-type fee.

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
    operators ||--o{ gates : "operates"

    parking_lots {
        bigint id PK
        string parking_lot_status
        string spot_strategy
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
        string floor_status
    }

    parking_spots {
        bigint id PK
        bigint floor_id FK
        string spot_number
        string parking_spot_status
        string vehicle_type
    }

    gates {
        bigint id PK
        bigint parking_lot_id FK
        bigint operator_id FK
        string gate_name
        string gate_type
        string gate_status
    }

    operators {
        bigint id PK
        string employee_name
        string email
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
        string vehicle_number UK
        string owner_name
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
        bigint operator_id FK
        datetime exit_time
        double amount
        string bill_status
    }

    payments {
        bigint id PK
        bigint bill_id FK
        string reference_number
        datetime payment_time
        string payment_status
        double amount
        string payment_mode
    }
```

> **Cross-schema references:** `tokens.spot_id` → `parking_spots.id`, `tokens.floor_id` → `floors.id`, `tokens.operator_id` → `operators.id`, `tokens.entry_gate_id` → `gates.id`, `bills.operator_id` → `operators.id`, and `bills.exit_gate_id` → `gates.id`.

### Key Schema Decisions
* **Composite Key on `allowed_vehicles`:** Because `ParkingLot` holds a `1 : M` list of enum values (`allowedVehicleTypes`), modeling it as a separate table with a composite primary key `(parking_lot_id, vehicle_type)` prevents duplicate vehicle-type entries per lot without needing a surrogate ID.
* **Foreign Keys on the "Many" Side:** All `1 : M` relationships place the FK on the child table (`floors.parking_lot_id`, `parking_spots.floor_id`, `gates.parking_lot_id`, `payments.bill_id`).
* **Strategies & Enums as Columns:** Storing statuses, `vehicle_type`, `gate_type`, `spot_strategy`, and `fee_strategy` as string/enum columns keeps the schema lean for a fixed set of values; if dynamic rules or per-type metadata are ever needed, they can be promoted to lookup tables.
* **Snapshot Denormalization on `tokens`:** Even though `parking_spots` already references `floors`, keeping `floor_id` on `tokens` captures an immutable entry snapshot for fast reads without joining through `parking_spots`.
* **1:1 `tokens` ↔ `bills`:** A unique constraint on `bills.token_id` guarantees a single parking session cannot be billed twice.

### 3. Situational Extension *(Not Implemented)*: Tracking Full Shift History

> **Out of Scope for This Application:** My current design assumes one `Gate` has one active `Operator` at a time and does **not** track historical shift assignments. The schema below illustrates only how I would evolve the design if a future requirement asked to preserve full multi-year shift history.

**Scenario:** Over the years, a single `Gate` is operated by many different operators across shifts, and a single `Operator` works shifts at many different gates. That turns the `Gate`–`Operator` relationship into a **many-to-many (`M : N`)** relationship, resolved via a dedicated **`gate_shifts`** mapping table:

```mermaid
erDiagram
    gates ||--o{ gate_shifts : "1 : M"
    gate_shifts }o--|| operators : "M : 1"

    gates {
        bigint id PK
        string gate_name
        string gate_type
    }

    gate_shifts {
        bigint id PK
        bigint gate_id FK "UNIQUE(gate_id, shift_start)"
        bigint operator_id FK
        datetime shift_start "UNIQUE(gate_id, shift_start)"
        datetime shift_end
    }

    operators {
        bigint id PK
        string employee_name
        string email
    }
```

* **Why `(gate_id, operator_id)` cannot be the primary key:** The same operator will work the same gate across many different shifts over time. Instead, `gate_shifts` uses a surrogate `id` PK alongside a `UNIQUE (gate_id, shift_start)` constraint so two operators cannot start conflicting shifts at the exact same gate simultaneously.
* **Shift timestamps move off `operators`:** Since shift timings belong to an assignment rather than a person permanently, `shift_start` and `shift_end` live on `gate_shifts`.
* **Current state vs. audit trail:** If fast live lookups are needed, `gates.operator_id` can still be kept to answer *"who is on duty right now?"*, while `gate_shifts` serves as the historical log.

---