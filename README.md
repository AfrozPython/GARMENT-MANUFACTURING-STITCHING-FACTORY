# STITCH NEXUS — Garment Manufacturing, Stitching Factory & AI-Ready ERP

STITCH NEXUS is a local-first, offline-capable **Java 17 + Spring Boot 3.3 + Apache POI** factory ERP designed for a ~100-employee garment & export textile manufacturing unit (men's/women's garments, children's apparel, and European-market children's play tents).

## 1. Windows Installation & Startup

### Prerequisites
- **Java 17+** (Eclipse Temurin / OpenJDK 17 or newer)
- **Apache Maven 3.9+** (for initial build; once `target/stitch-nexus-erp-1.0.0.jar` is built, Maven is not needed for daily runs)

### Quick Start
1. Extract `stitch-nexus-erp.zip` to a local folder (e.g., `C:\STITCH_NEXUS\`).
2. Double-click **`start-stitch-nexus.bat`** (or run `mvn spring-boot:run` in PowerShell / Command Prompt).
3. Open your browser at **`http://localhost:8080`**.
4. To package a standalone JAR for daily offline use:
   ```bat
   mvn clean package
   ```
   Afterwards, `start-stitch-nexus.bat` will launch `target\stitch-nexus-erp-1.0.0.jar` directly in seconds.

## 2. Permanent Local Excel Storage (`STITCH_NEXUS_DATA/`)
On first startup, STITCH NEXUS automatically creates `STITCH_NEXUS_DATA/` with **18 subdirectories** and **40 Apache POI `.xlsx` workbooks** (`Employees.xlsx`, `Employee_Attendance.xlsx`, `Stitching_Records.xlsx`, `Quality_Inspection.xlsx`, `Export_Orders.xlsx`, `AI_Analytics_Data.xlsx`, etc.).

- **Safe File Handling**: Per-workbook `ReentrantReadWriteLock`, atomic `.tmp` write-and-move replacement, automatic timestamps, and duplicate-ID prevention.
- **Database Migration Ready**: All services depend on the `DataRepository` interface (`com.stitchnexus.erp.storage.DataRepository`), allowing seamless future migration to PostgreSQL or MySQL without rewriting business logic. (Note: Excel does not provide full ACID database transactions.)
- **Offline UI**: Built with Bootstrap 5 & Chart.js plus a self-contained CSS theme and HTML5 Canvas chart fallback (`chart-fallback.js`) so every screen and chart works with **zero internet connection**.

## 3. Demo Roles & Credentials
Click the user pill in the top-right header to switch roles or sign in:
| Role | Username | Password |
| :--- | :--- | :--- |
| Super Administrator | `admin` | `admin123` |
| Factory Manager | `factory` | `factory123` |
| Production Manager | `prod` | `prod123` |
| Department Supervisor | `supervisor` | `sup123` |
| Quality Inspector | `qc` | `qc123` |
| HR Manager | `hr` | `hr123` |
| Accountant | `accounts` | `acc123` |
| Inventory Manager | `inventory` | `inv123` |
| Employee | `employee` | `emp123` |

## 4. Pre-Seeded DEMO Dataset & 5 Core Test Cases
All sample records are tagged `Record_Source = DEMO` (including **100 DEMO employees** `EMP-001`..`EMP-100`):
1. **Case 1 (Excess Stitching)**: `EMP-014` recorded **225 stitches** vs **180 standard** on *Collar Attachment* (`+25.0%` variance flagged).
2. **Case 2 (Poor Quality)**: `STR-001` / `QC-001` records 100 shirts completed -> **80 accepted (80.0% FPY)**, **15 rework (15.0%)**, **5 rejected (5.0%)**.
3. **Case 3 (Production Delay)**: `PO-2026-003` (1,000 T-shirts) has 600 completed, 400 pending with approaching deadline -> flagged `HIGH DELAY RISK`.
4. **Case 4 (Fabric Wastage)**: `CON-001` / `WST-001` records 500m issued, **65m wasted (13.0% wastage)**.
5. **Case 5 (Attendance & Payroll)**: Interactive 8-method payroll calculator with configurable policy rates and quality-linked incentives (never rewarding raw quantity when FPY is below threshold).

## 5. AI-Ready Data Platform Roadmap
- Currently runs **rule-based alerts & descriptive analytics** (`RuleEngine-v1.0`) across modules A–J with explicit confidence and supporting factors.
- Use **Excel Data Management -> Download Complete STITCH_NEXUS_DATA.zip** to feed external **Python, Pandas, NumPy, Scikit-learn, XGBoost, LightGBM, FastAPI, or Power BI** pipelines.
- Future garment defect computer vision (**OpenCV / PyTorch**) is documented as an optional external module using `STITCH_NEXUS_DATA/Defect_Images/`.
