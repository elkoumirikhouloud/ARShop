# AR Shop - try furniture at home before you buy it

A retail Augmented Reality Android app (Kotlin + ARCore). The user picks one of 15 pieces of furniture in
the catalog, taps the floor, and a **real-size** 3D version appears in the room with its name and
price. The user can walk around it, move it, rotate it, change its color, measure the free space,
and add it to a shopping cart.

No AI model is used: everything relies on ARCore tracking.

## AR technologies used (course requirements)
- **Markerless tracking** - ARCore detects floors and tables by itself (camera + motion sensors),
  no printed marker needed.
- **Superimposition** - virtual products, labels and measure lines are drawn over the live camera feed
  and stay fixed to the real world.

## Features
| Feature | What it does | Where in the code |
|---|---|---|
| Catalog from JSON | 15 products in 7 categories, with price, real size, 3D model | `assets/products.json`, `Product.kt` |
| Category filter | "All" + one button per category to filter the product bar | `MainActivity.showCategory` |
| Real 3D models (.glb) | Loaded from `assets/models/`, auto-resized to the real catalog size | `ProductModelFactory.kt`, `FitModelNode.kt` |
| Block models (fallback) | Built from simple blocks using the real sizes in cm. Scaling is disabled so the preview is honest | `ProductModelFactory.kt` |
| Gestures | Drag to move, twist with two fingers to rotate | `MainActivity.placeProduct` |
| Floating labels | Name + price above each product, always facing the user | `FaceCameraNode.kt` |
| Info card | Tap a placed product: details, change color, add to cart, delete | `MainActivity.showInfo` |
| Color variants | 3 colors per product, applied live | `MainActivity.nextColor` |
| Shopping cart | Groups items by product and color, shows the total in euros | `Cart.kt` |
| AR tape measure | Tap 2 points on the floor to see the distance (check if the sofa fits) | `MeasureTool.kt` |
| Surface hint | Tells the user when ARCore has found a surface | `MainActivity.onCreate` |

## Catalog: 15 products with real 3D models
| Product | Category | Price | Size W x D x H (cm) | 3D model |
|---|---|---|---|---|
| Oslo 3-Seat Sofa | Living room | 449 € | 200 x 84 x 94 | loungeSofa.glb |
| Blue Design Sofa | Living room | 599 € | 220 x 81 x 79 | loungeDesignSofa.glb |
| Red Armchair | Living room | 249 € | 90 x 75 x 84 | loungeChair.glb |
| Wooden Coffee Table | Living room | 89 € | 110 x 67 x 38 | tableCoffee.glb |
| TV Cabinet | Living room | 159 € | 160 x 50 x 62 | cabinetTelevision.glb |
| Dining Table | Dining room | 299 € | 180 x 96 x 70 | table.glb |
| Modern Dining Chair | Dining room | 59 € | 42 x 42 x 97 | chairModernCushion.glb |
| Work Desk | Office | 179 € | 140 x 75 x 73 | desk.glb |
| Office Chair | Office | 129 € | 65 x 61 x 118 | chairDesk.glb |
| Double Bed | Bedroom | 399 € | 178 x 210 x 70 | bedDouble.glb |
| Console Table | Bedroom | 119 € | 100 x 42 x 72 | sideTableDrawers.glb |
| Open Bookshelf | Storage | 99 € | 80 x 50 x 176 | bookcaseOpen.glb |
| Floor Lamp | Lighting | 49 € | 28 x 33 x 160 | lampRoundFloor.glb |
| Potted Plant | Decoration | 29 € | 32 x 37 x 100 | pottedPlant.glb |
| Red Rug | Decoration | 79 € | 230 x 135 x 1 | rugRectangle.glb |

Products and prices are fictional (demo catalog). Real sizes were chosen for one side of each product
and the two other sides follow the proportions of the 3D model.

### 3D models
- Source: **Kenney "Furniture Kit"** (https://kenney.nl/assets/furniture-kit), license **CC0**
  (free use, attribution not required but appreciated).
- Format: **glTF Binary (.glb)**, stored in `app/src/main/assets/models/`.
- Preparation: the original materials were "unlit" (flat colors). They were switched to standard lit
  materials (metallic 0, roughness 0.85) so the AR lighting gives them shading and depth.
- In the app, each model is **resized automatically** to the real size in `products.json`
  (`FitModelNode.kt`: scale = real size / model bounding box), centered on the anchor,
  with its bottom on the floor.
- If a .glb file is missing or cannot be read, the app shows a simple block version instead.
- Real models keep their own colors (the Color button only changes block models).

### Use another model
1. Get a model in **.glb** (or convert .obj / .fbx in **Blender**: *File -> Import*, then
   *File -> Export -> glTF 2.0*, format **glTF Binary (.glb)**).
2. Copy it to `app/src/main/assets/models/`.
3. Add or edit an entry in `products.json` with `"model": "models/yourFile.glb"` and realistic sizes.

## Add a new product (no code change)
Add an entry in `app/src/main/assets/products.json`:
```json
{ "id": "chair", "name": "Simple Chair", "category": "Dining", "price": 35.0,
  "widthCm": 45, "depthCm": 45, "heightCm": 45, "shape": "box", "model": "models/chair.glb",
  "description": "...", "colors": ["#FFFFFF"], "colorNames": ["White"] }
```
Available shapes (used when there is no model): `box`, `cylinder`, `sphere`, `table`, `sofa`, `shelf`, `lamp`.
Leave `"model": ""` to use blocks only.

## Requirements
- Android Studio (Hedgehog or newer) with Android SDK 34
- An ARCore-supported Android phone with USB debugging enabled
  (list: https://developers.google.com/ar/devices) and "Google Play Services for AR"
- Internet on first build so Gradle can download dependencies

## Run it
1. Android Studio -> **Open** -> select the `ARShop` folder, wait for **Gradle Sync**.
2. Connect your phone by USB, press **Run**.
3. Allow the camera, move the phone slowly until white dots appear on the floor.
4. Pick a category, then a product in the bottom bar, and tap the floor.
5. Tap the product to open its card. Use **Measure** at the top to measure a distance.

## Test checklist (for the report)
- [ ] Hint changes when a surface is found
- [ ] Each of the 15 products loads its real 3D model and is placed at the right size (check with a real tape measure)
- [ ] Category buttons filter the product bar
- [ ] Products stay in place when walking around them
- [ ] Move and rotate gestures work, pinch does not change the size
- [ ] Info card shows "Original (real 3D model)"; Color button shows a message for real models
- [ ] Cart counts items and computes the right total
- [ ] Measure mode: distance close to a real tape measure (note the error in %)
- [ ] Delete and Clear remove objects

## Project structure
```
app/src/main/
  assets/products.json          catalog data
  assets/models/                real 3D models (.glb)
  java/com/example/arshop/
    MainActivity.kt             screen, taps, info card, cart dialog, measure mode
    Product.kt                  Product data + JSON loader
    ProductModelFactory.kt      loads .glb models, or builds block models (fallback)
    FitModelNode.kt             resizes a .glb model to its real size
    FaceCameraNode.kt           labels that always face the camera
    MeasureTool.kt              AR tape measure
    Cart.kt                     shopping cart
  res/layout/activity_main.xml  AR view, top buttons, info card, catalog bar
  res/layout/label.xml          floating text label
```

## Ideas for later
- Screenshot / share the room
- Bonus: an object detection model to recognize real furniture

## Troubleshooting
- Emulator: ARCore needs an AR-enabled emulator image; a real phone is easier.
- "Unsupported Gradle/AGP": accept the upgrade proposed by Android Studio.
- No surface dots: use a well-lit, textured floor (plain white surfaces are hard to track).
