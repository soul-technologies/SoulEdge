# SoulEdge

A material takeoff calculator for a gypsum board (drywall) contractor, built for the
Egyptian market. Arabic first, right to left, with the trade's own words: أوميجا، سي،
زوي، جنش، تيش، عصفورة، شاش، معجون.

Pick the work type (سقف فلات، بيت نور، حيطة تبطين، قاطع), enter the dimensions in
centimetres, choose the spacings, and the app produces the full buy list in the order a
crew actually buys: boards, omega, CD, angle, track, studs, hanger parts, screws, tape,
compound, insulation. Every line shows the calculated quantity and what to buy in sale
units (3 m or 4 m profile lengths, boxes of screws, rolls of tape, bags of compound).

Built by Soul Technologies. Credits: AHMED ADEL.

## Coefficients

| Material | Rule |
| --- | --- |
| Boards | 0.278 board/m² (120x300, 3.6 m²) or 0.347 (120x240, 2.88 m²) |
| Omega | 1 ÷ spacing in metres (40 cm = 2.50, 50 = 2.00, 60 = 1.67) |
| CD | 1 ÷ spacing (60 = 1.67, 80 = 1.25, 100 = 1.00) |
| Angle (زوي) | perimeter ÷ area |
| U track | 2 × (length + height) ÷ area |
| C stud | 1 ÷ spacing |
| Hanger points | 1 ÷ (CD spacing × hanger spacing), hangers 60-80 cm |
| Drywall screws | 20 per m² (range 18-22) |
| Self-tapping screws | 4 per stud, 14 per omega run |
| Tape | 1.4 m/m² (range 1.3-1.5) |
| Compound | 0.5 kg/m² per face |
| Insulation | 1.0 m²/m² of partition |
| Waste | 10% flat, 15% decorative/light cove, 20% curves |

Waste is applied per room, quantities are summed for the job, and the job is rounded up
into sale units once. Never per room.

## Two things the app insists on

1. **Omega spacing.** Knauf specifies 40-50 cm. The Egyptian market often runs 60 cm, and
   the ceiling sags. The app shows both and says which one is correct.
2. **The suspension systems are different parts.** جنش is one piece per point. A تيش set is
   أكمون + تيش + عصفورة + 2 صامولة per point. They are never mixed.

## Numbers the app does not invent

Coefficients it could not source (the light-cove frame, pack sizes, prices) are editable
fields marked as the contractor's own number.

## The project editor (2.0)

A job is a project, and a project holds more than one shape: rooms, ceilings,
lining walls, partitions, a curved run. They all sit on one plan, each with its
own kind, its own dimensions and its own settings. Tap a shape to pick it, drag
it to move it on the plan, duplicate it, delete it, or open it to change its
numbers. Pinch to zoom the plan.

The project totals the quantities across every shape in buying order and gives
one quote for the whole job. The editor never computes a quantity itself: every
number still comes from `Calc` through `Project.lines()`, so moving a shape
around the plan changes nothing but its position.

## The 3D view (2.0)

The plan lifts into a simple 3D model: ceilings flat at the height he set, walls
and partitions standing on the floor, a curved run following its own outline.
One finger turns it. It is a view, not an editor - nothing is drawn in 3D.

The renderer is plain OpenGL ES 2.0: one triangle list, one shader, no
textures, no assets, no third-party engine. The geometry is built once when the
project changes and drawn in a single call, which is what keeps it smooth on a
4 GB phone.

## Build

    ./gradlew :app:testDebugUnitTest
    ./gradlew :app:assembleDebug

The release APK is built and signed by GitHub Actions; the signing key lives only in the
repository's encrypted secrets, never in the tree.
