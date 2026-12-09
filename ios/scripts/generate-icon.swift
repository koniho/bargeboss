#!/usr/bin/env swift
// Package the canonical painted tug for both native hosts and store listings.
import AppKit
import CoreGraphics

let root = URL(fileURLWithPath: #filePath).deletingLastPathComponent()
    .deletingLastPathComponent().deletingLastPathComponent()
let source = NSImage(contentsOf: root.appendingPathComponent("assets/branding/tug-icon-v1.png"))!
var bounds = CGRect(origin: .zero, size: source.size)
let original = source.cgImage(forProposedRect: &bounds, context: nil, hints: nil)!

func export(_ path: String, size: Int, monochrome: Bool = false) throws {
    let context = CGContext(data: nil, width: size, height: size, bitsPerComponent: 8,
        bytesPerRow: size * 4, space: CGColorSpace(name: CGColorSpace.sRGB)!,
        bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
    context.interpolationQuality = .high
    context.draw(original, in: CGRect(x: 0, y: 0, width: size, height: size))
    if monochrome {
        let pixels = context.data!.assumingMemoryBound(to: UInt8.self)
        for i in stride(from: 0, to: size * size * 4, by: 4) {
            let gray = UInt8((Int(pixels[i]) * 54 + Int(pixels[i + 1]) * 183 + Int(pixels[i + 2]) * 19) / 256)
            pixels[i] = gray; pixels[i + 1] = gray; pixels[i + 2] = gray
        }
    }
    let output = root.appendingPathComponent(path)
    try FileManager.default.createDirectory(at: output.deletingLastPathComponent(), withIntermediateDirectories: true)
    let png = NSBitmapImageRep(cgImage: context.makeImage()!).representation(using: .png, properties: [:])!
    try png.write(to: output)
}
let catalog = "ios/BargeBoss/Assets.xcassets/AppIcon.appiconset"
try export("\(catalog)/icon_light.png", size: 1024)
try export("\(catalog)/icon_dark.png", size: 1024)
try export("\(catalog)/icon_tinted.png", size: 1024, monochrome: true)
for (density, size) in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)] {
    try export("res/drawable-\(density)/icon.png", size: size)
}
try export("assets/branding/google-play-icon.png", size: 512)
try export("out/icon-review/tug-icon-64.png", size: 64)
print("Generated Android launcher, Google Play, and opaque iOS default/dark/tinted icons")
