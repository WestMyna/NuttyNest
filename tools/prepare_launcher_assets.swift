#!/usr/bin/env swift

import CoreGraphics
import Foundation
import ImageIO
import UniformTypeIdentifiers

func load(_ path: String) -> CGImage {
    let url = URL(fileURLWithPath: path)
    guard
        let source = CGImageSourceCreateWithURL(url as CFURL, nil),
        let image = CGImageSourceCreateImageAtIndex(source, 0, nil)
    else { fatalError("Cannot read \(path)") }
    return image
}

func makeContext(width: Int, height: Int, opaque: Bool = false) -> (CGContext, UnsafeMutableRawPointer) {
    let data = calloc(width * height, 4)!
    guard let context = CGContext(
        data: data,
        width: width,
        height: height,
        bitsPerComponent: 8,
        bytesPerRow: width * 4,
        space: CGColorSpaceCreateDeviceRGB(),
        bitmapInfo: (opaque ? CGImageAlphaInfo.noneSkipLast : CGImageAlphaInfo.premultipliedLast).rawValue |
            CGBitmapInfo.byteOrder32Big.rawValue
    ) else { fatalError("Cannot create \(width)x\(height) context") }
    return (context, data)
}

func writePNG(_ image: CGImage, _ path: String) {
    let url = URL(fileURLWithPath: path)
    try! FileManager.default.createDirectory(
        at: url.deletingLastPathComponent(),
        withIntermediateDirectories: true
    )
    guard let destination = CGImageDestinationCreateWithURL(
        url as CFURL,
        UTType.png.identifier as CFString,
        1,
        nil
    ) else { fatalError("Cannot create \(path)") }
    CGImageDestinationAddImage(destination, image, nil)
    guard CGImageDestinationFinalize(destination) else { fatalError("Cannot write \(path)") }
}

func alphaBounds(_ image: CGImage) -> CGRect {
    let width = image.width
    let height = image.height
    let (context, data) = makeContext(width: width, height: height)
    defer { free(data) }
    context.draw(image, in: CGRect(x: 0, y: 0, width: width, height: height))
    let bytes = data.bindMemory(to: UInt8.self, capacity: width * height * 4)
    var minX = width
    var minY = height
    var maxX = -1
    var maxY = -1
    for y in 0..<height {
        for x in 0..<width where bytes[(y * width + x) * 4 + 3] > 8 {
            minX = min(minX, x)
            minY = min(minY, y)
            maxX = max(maxX, x)
            maxY = max(maxY, y)
        }
    }
    guard maxX >= minX, maxY >= minY else { return CGRect(x: 0, y: 0, width: width, height: height) }
    return CGRect(x: minX, y: minY, width: maxX - minX + 1, height: maxY - minY + 1)
}

func fit(_ source: CGSize, inside target: CGSize) -> CGSize {
    let scale = min(target.width / source.width, target.height / source.height)
    return CGSize(width: source.width * scale, height: source.height * scale)
}

func resized(_ image: CGImage, width: Int, height: Int, opaque: Bool = false) -> CGImage {
    let (context, data) = makeContext(width: width, height: height, opaque: opaque)
    defer { free(data) }
    context.interpolationQuality = .high
    context.draw(image, in: CGRect(x: 0, y: 0, width: width, height: height))
    return context.makeImage()!
}

func makeForeground(_ image: CGImage) -> CGImage {
    let bounds = alphaBounds(image).integral
    let cropped = image.cropping(to: bounds)!
    let canvas = 1024
    let target = fit(
        CGSize(width: cropped.width, height: cropped.height),
        inside: CGSize(width: 610, height: 610)
    )
    let (context, data) = makeContext(width: canvas, height: canvas)
    defer { free(data) }
    context.interpolationQuality = .high
    context.draw(
        cropped,
        in: CGRect(
            x: (CGFloat(canvas) - target.width) / 2,
            y: (CGFloat(canvas) - target.height) / 2,
            width: target.width,
            height: target.height
        )
    )
    return context.makeImage()!
}

func makeBackground() -> CGImage {
    let width = 1024
    let height = 1024
    let (context, data) = makeContext(width: width, height: height, opaque: true)
    defer { free(data) }
    let bytes = data.bindMemory(to: UInt8.self, capacity: width * height * 4)
    for y in 0..<height {
        for x in 0..<width {
            let normalized = (Double(x) - 511.5) / 511.5
            let boundary = 588.0 - 76.0 * (1.0 - normalized * normalized)
            let cream = Double(y) >= boundary
            let offset = (y * width + x) * 4
            bytes[offset] = cream ? 0xF7 : 0xDC
            bytes[offset + 1] = cream ? 0xEB : 0xF0
            bytes[offset + 2] = cream ? 0xD3 : 0xFA
            bytes[offset + 3] = 0xFF
        }
    }
    return context.makeImage()!
}

func drawAlphaShape(_ image: CGImage, into context: CGContext, rect: CGRect) {
    context.draw(image, in: rect)
}

func makeMonochrome(head: CGImage, nut: CGImage) -> CGImage {
    let canvas = 1024
    let (context, data) = makeContext(width: canvas, height: canvas)
    defer { free(data) }
    context.interpolationQuality = .high

    let headCrop = head.cropping(to: alphaBounds(head).integral)!
    let nutCrop = nut.cropping(to: alphaBounds(nut).integral)!
    let headSize = fit(CGSize(width: headCrop.width, height: headCrop.height), inside: CGSize(width: 500, height: 440))
    let nutSize = fit(CGSize(width: nutCrop.width, height: nutCrop.height), inside: CGSize(width: 170, height: 190))

    drawAlphaShape(
        headCrop,
        into: context,
        rect: CGRect(x: (CGFloat(canvas) - headSize.width) / 2, y: 420, width: headSize.width, height: headSize.height)
    )
    drawAlphaShape(
        nutCrop,
        into: context,
        rect: CGRect(x: (CGFloat(canvas) - nutSize.width) / 2, y: 275, width: nutSize.width, height: nutSize.height)
    )

    let bytes = data.bindMemory(to: UInt8.self, capacity: canvas * canvas * 4)
    for index in 0..<(canvas * canvas) {
        let offset = index * 4
        bytes[offset] = 0
        bytes[offset + 1] = 0
        bytes[offset + 2] = 0
    }
    return context.makeImage()!
}

func makeScreenshotFrame() -> CGImage {
    let width = 1080
    let height = 1920
    let (context, data) = makeContext(width: width, height: height)
    defer { free(data) }
    let frame = CGRect(x: 30, y: 30, width: 1020, height: 1860)
    let path = CGPath(roundedRect: frame, cornerWidth: 84, cornerHeight: 84, transform: nil)
    context.addPath(path)
    context.setStrokeColor(CGColor(red: 91 / 255, green: 59 / 255, blue: 38 / 255, alpha: 1))
    context.setLineWidth(14)
    context.strokePath()
    context.setFillColor(CGColor(red: 91 / 255, green: 59 / 255, blue: 38 / 255, alpha: 1))
    context.fillEllipse(in: CGRect(x: 462, y: 52, width: 156, height: 28))
    return context.makeImage()!
}

func circleIcon(_ image: CGImage, size: Int) -> CGImage {
    let (context, data) = makeContext(width: size, height: size)
    defer { free(data) }
    context.addEllipse(in: CGRect(x: 0, y: 0, width: size, height: size))
    context.clip()
    context.interpolationQuality = .high
    context.draw(image, in: CGRect(x: 0, y: 0, width: size, height: size))
    return context.makeImage()!
}

guard CommandLine.arguments.count == 5 else {
    fatalError("usage: prepare_launcher_assets.swift FOREGROUND.png STORE_ICON.png FEATURE.png PROJECT_ROOT")
}

let generatedForeground = load(CommandLine.arguments[1])
let generatedStoreIcon = load(CommandLine.arguments[2])
let generatedFeature = load(CommandLine.arguments[3])
let root = CommandLine.arguments[4]
let launcherDir = "\(root)/design/processed/launcher"
let storeDir = "\(root)/design/processed/store"

let foreground = makeForeground(generatedForeground)
let background = makeBackground()
let monochrome = makeMonochrome(
    head: load("\(root)/design/processed/light/ic_nav_burrow_filled.png"),
    nut: load("\(root)/design/processed/light/ic_nut.png")
)
let storeIcon = resized(generatedStoreIcon, width: 512, height: 512, opaque: true)
let feature = resized(generatedFeature, width: 1024, height: 500, opaque: true)
let screenshotFrame = makeScreenshotFrame()

writePNG(foreground, "\(launcherDir)/ic_launcher_foreground.png")
writePNG(background, "\(launcherDir)/ic_launcher_background.png")
writePNG(monochrome, "\(launcherDir)/ic_launcher_monochrome.png")
writePNG(storeIcon, "\(storeDir)/store_icon.png")
writePNG(feature, "\(storeDir)/store_feature_graphic.png")
writePNG(screenshotFrame, "\(storeDir)/store_screenshot_frame.png")

let adaptiveSizes = [("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)]
for (density, size) in adaptiveSizes {
    let directory = "\(root)/app/src/main/res/mipmap-\(density)"
    writePNG(resized(foreground, width: size, height: size), "\(directory)/ic_launcher_foreground.png")
    writePNG(resized(background, width: size, height: size, opaque: true), "\(directory)/ic_launcher_background.png")
    writePNG(resized(monochrome, width: size, height: size), "\(directory)/ic_launcher_monochrome.png")
}

let legacySizes = [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]
for (density, size) in legacySizes {
    let directory = "\(root)/app/src/main/res/mipmap-\(density)"
    writePNG(resized(storeIcon, width: size, height: size, opaque: true), "\(directory)/ic_launcher.png")
    writePNG(circleIcon(storeIcon, size: size), "\(directory)/ic_launcher_round.png")
}
