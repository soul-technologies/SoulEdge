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

## Jobs, and drawing inside a drawing (2.1)

**The jobs list.** Every saved job is one row: its name, how many shapes, its area,
its quote and its date. Tap it to open it. The three dots hold the actions on the job
itself: rename, duplicate (shapes and nesting come with it) and delete, with a confirm
before anything goes. The same three actions sit in the job's own menu inside the
editor, so he does not have to leave the plan to rename or copy the job he is on.

**A shape inside a shape.** Real work nests: a light cove sits inside a flat ceiling,
and other work overlaps the same way. So a shape can name the shape it sits inside:

- "جوّه" on a selected shape adds a new shape inside it, on its corner, with the
  nesting set.
- Drag a shape over another one and the plan reads that it is inside it; drag it out
  and it is on its own again.
- A tap picks the deepest shape, so the cove is selected and edited on its own, not
  the ceiling under it.
- The selected shape carries his switch: **ينزل من اللي حواليه** (its area comes off
  the shape around it) or **بيتحسب لوحده** (counted on its own). The default is the
  deducted reading, because a cove inside a ceiling means fewer flat boards there.

**The arithmetic.** `Calc` owns it, as before. `grossArea` is the shape's own area,
`deduction` is what the deducted shapes nested inside it take off, `netArea` is what it
bills, and `projectTakeoffs` is the only thing the screens read. The steps show the
subtraction (`20 - 6 (بيت نور) = 14`), so the number on the quote is never a mystery.
Position on the plan is not a quantity: moving a shape changes no number, and a test
pins that.

In 3D a nested ceiling sits at its own level inside the one around it - the cove is
recessed up into the slab, not stacked on top of it.

## The thirteen he chose (2.2)

The rule over all of it: **nothing happens on its own.** Wherever the app could decide
or compute something for him, it asks, or it lets him overwrite, and his number wins.

**2. The customer, kept with the job.** Name, phone and address are fields on the job
and they are saved with it. They print on the quote and on the client page, so sending
an offer does not need a second look at the phone.

**3. Ready layouts.** Four starting points - a three-bedroom flat, a small flat, a shop
and a villa floor - each a real set of shapes with real sizes laid out on the plan. He
picks one and it opens as an ordinary job: every shape editable, every number his. A
template is never applied on its own and it locks nothing.

**4. The 3D picture with the quote.** The 3D view is drawn into a bitmap on the CPU, not
grabbed from the GL surface, so the picture is exactly the model with the job's name,
the customer and the total on it, and it goes out on WhatsApp with the quote. No cost
and no margin on it: it is the customer's page.

**9. Photos and notes.** Photos of the job live in the app's own folder - not in the
gallery cache - so a quote from three weeks ago still has its pictures. Notes are typed
on the job and stay with it; they never appear on the client page.

**10. Drawing over a photo.** Photograph the room or a printed plan (camera or gallery)
and it goes under the plan at its own scale, with the drawing on top of it. The shapes
are still centimetres; the photo is just underneath.

**11. Columns and obstacles, each with its own switch.** A column or a beam is drawn
inside the shape on the plan. It comes off the ceiling **only when its switch is on**;
off, it is drawn and counted as nothing. The formula shows the deduction
(`22.5 - 0.16 (عائق) = 22.34`), and the column moves with the shape when the shape moves.

**12. Undo and redo that he picks from.** Not one button that walks the whole drawing
backwards. Every change is one line in **السجل**, with **رجّعها** on it, and undoing a
line puts back that change and nothing else: the shape that was made wider goes back,
the shape added after it stays. **أعدها** puts it back again.

**13. Openings on the wall.** A door or a window is drawn on the wall it sits in, at
the distance he types from the wall's corner, and its area comes off that wall. Moving
the opening along the wall changes the drawing and never changes the quantity.

**14. Repeating a shape in a grid.** Rows, columns and the gap between them, typed on
the drawing. The shape he selected is the first cell and the copies are ordinary
shapes - movable, editable, deletable one at a time.

**15. The cutting plan.** Three ways to cut the same shape are drawn board by board:
strips along the length, strips across, and the same pieces turned to use fewer boards.
Each proposal shows its board count and its waste, the one with the fewest boards is
marked, and **he picks**. A piece he types himself is packed with the rest. The pieces
come from the shape's own size and the board he chose; a hand-drawn shape is cut on the
box around it and the screen says so.

**16. The light cove's LED.** Off until he turns it on. Then the strip runs the cove's
length plus the spare he types, the rolls are counted from the roll length, and the
drivers from the watts per metre and what one driver carries. Every one of those numbers
is editable, and the line says plainly that they are his numbers.

**17. The scale from a photo.** He marks a length he knows on the photo - a 90 cm door -
and types it. The photo's scale changes and every shape is multiplied by the same
factor, so the plan and the photo agree from then on. Until he measures, the app says
the scale is not set.

**18. The client view.** A page with the job's name, the customer, the work with its
areas, and the total. No cost, no margin, no profit, no editing, and none of his notes.

## What came after the thirteen (2.2)

**The shape library.** Six geometries, each generated from numbers he types and never
from a box drawn around it: rectangle, circle (πr²), triangle (½ base × height), stepped
(a sum of his steps), free polygon (his own points), and an arc band (radius × sweep ×
band width). A shape is picked when it is added and can be changed afterwards, and the
plan, the 3D, the nesting, the cutting plan and the quantities all read the same outline.
Every shape shows the numbers that drive it and the area and perimeter it bills; the
edge of the drawing carries handles, and pulling one writes the number behind it. A
drawn outline's points are his: tap a point to take it out, tap an edge to add one, pull
any point to move it.

**The details library.** Four pieces he can put on a shape: a cove along an edge, a
tightened centre pulled in from every side, stepped decor around the shape, and a
partition with a door. Each one adds its own takeoff line from his own sizes - a
partition's door is taken off its area because a doorway is not boarded - and each one
is drawn where it sits on the plan.

**Warnings that never block.** Before a quote goes out, the app says what looks wrong:
a shape bigger than the shape it sits inside, an obstacle eating most of its shape, a
wall under two metres, a shape over 100 m², zero boards, or a total of zero because the
prices are missing. Nothing is corrected and nothing is blocked; he reads it, jumps to
the shape, or puts it away for that job.

**His own materials, and his own lines.** A material the app does not know about is typed
on the prices screen with its unit and price and keeps a stable key, so it survives app
updates and his jobs keep their prices. An extra line can be added to any job with the
quantity he sets. Every line of the buy list takes his own quantity, with the calculated
number still shown beside it, and nothing is ever recalculated on top of his number.

**Drawing in 3D.** In the 3D view he taps the floor to put a corner, turns the model to
see it, takes a corner back, and finishes. The tap is unprojected through the same camera
the picture uses, so the corner lands where the picture says it did; the shape is created
when he finishes, and a drawing with fewer than three corners is dropped rather than
saved as a line. The 3D view also edits the length, width, height and drop of the shape
he picks.

**What is still not in it:** the PDF quote, labour cost, deposit and tax, the expected
duration and the tickable buying list. He was asked and said he does not want them.
