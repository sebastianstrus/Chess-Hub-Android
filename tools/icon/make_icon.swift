// Builds the Android adaptive icon layers from the iOS icon (macOS only).
//   swift tools/icon/make_icon.swift <chess_hub_icon.png> app/src/main
//
// The gold frame of the iOS icon would be cut off by the round and "squircle" masks Android
// launchers apply, so the artwork is split in two: the medallion becomes the foreground and the
// checkerboard is redrawn edge to edge as the background.
import AppKit

let source = NSImage(contentsOfFile: CommandLine.arguments[1])!.cgImage(forProposedRect: nil, context: nil, hints: nil)!
let main = URL(fileURLWithPath: CommandLine.arguments[2])
let srgb = CGColorSpace(name: CGColorSpace.sRGB)!

// Geometry of the medallion inside the 1024 px artwork, and its size on the 108 dp canvas.
let centre = CGPoint(x: 512, y: 503), radius: CGFloat = 401
let medallionDp: CGFloat = 64

func context(_ size: Int) -> CGContext {
    let c = CGContext(data: nil, width: size, height: size, bitsPerComponent: 8, bytesPerRow: 0, space: srgb,
                      bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    c.interpolationQuality = .high
    return c
}

func save(_ c: CGContext, _ path: String) {
    let url = main.appendingPathComponent(path)
    try! FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    try! NSBitmapImageRep(cgImage: c.makeImage()!).representation(using: .png, properties: [:])!.write(to: url)
}

func foreground(_ size: Int) -> CGContext {
    let c = context(size)
    let dp = CGFloat(size) / 108, mid = CGFloat(size) / 2
    let r = medallionDp / 2 * dp, scale = r / radius
    let circle = CGRect(x: mid - r, y: mid - r, width: 2 * r, height: 2 * r)
    c.setShadow(offset: CGSize(width: 0, height: -1.2 * dp), blur: 3 * dp, color: CGColor(gray: 0, alpha: 0.75))
    c.setFillColor(CGColor(gray: 0.06, alpha: 1))
    c.fillEllipse(in: circle)
    c.setShadow(offset: .zero, blur: 0, color: nil)
    c.addEllipse(in: circle)
    c.clip()
    let side = 1024 * scale
    c.draw(source, in: CGRect(x: mid - centre.x * scale, y: mid - (1024 - centre.y) * scale, width: side, height: side))
    return c
}

func background(_ size: Int) -> CGContext {
    let c = context(size)
    let dp = CGFloat(size) / 108
    let tile = 156 * (medallionDp / 2 / radius) * dp          // same squares as on the artwork
    let mid = CGFloat(size) / 2
    for row in -6...6 {
        for column in -6...6 {
            let light = (row + column) % 2 == 0
            c.setFillColor(light ? CGColor(srgbRed: 0.80, green: 0.73, blue: 0.63, alpha: 1)
                                 : CGColor(srgbRed: 0.085, green: 0.085, blue: 0.095, alpha: 1))
            c.fill(CGRect(x: mid + CGFloat(column) * tile, y: mid + CGFloat(row) * tile, width: tile + 0.5, height: tile + 0.5))
        }
    }
    // Soft vignette towards the edges, as on the artwork.
    let gradient = CGGradient(colorsSpace: srgb, colors: [CGColor(gray: 0, alpha: 0), CGColor(gray: 0, alpha: 0.45)] as CFArray, locations: [0.45, 1])!
    c.drawRadialGradient(gradient, startCenter: CGPoint(x: mid, y: mid), startRadius: 0, endCenter: CGPoint(x: mid, y: mid),
                         endRadius: CGFloat(size) * 0.62, options: .drawsAfterEndLocation)
    return c
}

for (density, size) in [("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)] {
    save(foreground(size), "res/mipmap-\(density)/ic_launcher_foreground.png")
    save(background(size), "res/mipmap-\(density)/ic_launcher_background.png")
}

// Store listing icon: the original artwork, 512 px.
let store = context(512)
store.setFillColor(CGColor(gray: 0, alpha: 1)); store.fill(CGRect(x: 0, y: 0, width: 512, height: 512))
store.draw(source, in: CGRect(x: 0, y: 0, width: 512, height: 512))
save(store, "ic_launcher-playstore.png")
