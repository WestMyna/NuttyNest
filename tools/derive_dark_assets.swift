#!/usr/bin/env swift

import CoreGraphics
import Foundation
import ImageIO
import UniformTypeIdentifiers

struct RGB {
    var r: Double
    var g: Double
    var b: Double
}

func distance(_ a: RGB, _ b: RGB) -> Double {
    let dr = a.r - b.r
    let dg = a.g - b.g
    let db = a.b - b.b
    return sqrt(dr * dr + dg * dg + db * db)
}

func hsl(_ rgb: RGB) -> (h: Double, s: Double, l: Double) {
    let maximum = max(rgb.r, rgb.g, rgb.b)
    let minimum = min(rgb.r, rgb.g, rgb.b)
    let delta = maximum - minimum
    let lightness = (maximum + minimum) / 2
    guard delta > 0 else { return (0, 0, lightness) }

    let saturation = delta / (1 - abs(2 * lightness - 1))
    let hue: Double
    if maximum == rgb.r {
        hue = 60 * (((rgb.g - rgb.b) / delta).truncatingRemainder(dividingBy: 6))
    } else if maximum == rgb.g {
        hue = 60 * (((rgb.b - rgb.r) / delta) + 2)
    } else {
        hue = 60 * (((rgb.r - rgb.g) / delta) + 4)
    }
    return (hue < 0 ? hue + 360 : hue, saturation, lightness)
}

func rgb(h: Double, s: Double, l: Double) -> RGB {
    guard s > 0 else { return RGB(r: l, g: l, b: l) }
    let chroma = (1 - abs(2 * l - 1)) * s
    let x = chroma * (1 - abs((h / 60).truncatingRemainder(dividingBy: 2) - 1))
    let m = l - chroma / 2
    let base: RGB
    switch h {
    case 0..<60: base = RGB(r: chroma, g: x, b: 0)
    case 60..<120: base = RGB(r: x, g: chroma, b: 0)
    case 120..<180: base = RGB(r: 0, g: chroma, b: x)
    case 180..<240: base = RGB(r: 0, g: x, b: chroma)
    case 240..<300: base = RGB(r: x, g: 0, b: chroma)
    default: base = RGB(r: chroma, g: 0, b: x)
    }
    return RGB(r: base.r + m, g: base.g + m, b: base.b + m)
}

func hex(_ value: Int) -> RGB {
    RGB(
        r: Double((value >> 16) & 0xff) / 255,
        g: Double((value >> 8) & 0xff) / 255,
        b: Double(value & 0xff) / 255
    )
}

func distanceFromTransparency(alphas: [Double], width: Int, height: Int) -> [Int] {
    let unreachable = width + height
    var distances = [Int](repeating: unreachable, count: alphas.count)
    var queue = [Int]()
    for index in alphas.indices where alphas[index] < 0.04 {
        distances[index] = 0
        queue.append(index)
    }
    var cursor = 0
    while cursor < queue.count {
        let index = queue[cursor]
        cursor += 1
        let x = index % width
        let y = index / width
        let nextDistance = distances[index] + 1
        if x > 0 {
            let next = index - 1
            if nextDistance < distances[next] { distances[next] = nextDistance; queue.append(next) }
        }
        if x + 1 < width {
            let next = index + 1
            if nextDistance < distances[next] { distances[next] = nextDistance; queue.append(next) }
        }
        if y > 0 {
            let next = index - width
            if nextDistance < distances[next] { distances[next] = nextDistance; queue.append(next) }
        }
        if y + 1 < height {
            let next = index + width
            if nextDistance < distances[next] { distances[next] = nextDistance; queue.append(next) }
        }
    }
    return distances
}

func connectedComponentsNearEdge(mask: [Bool], edgeDistances: [Int], width: Int, height: Int, edgeLimit: Int) -> [Bool] {
    var visited = [Bool](repeating: false, count: mask.count)
    var kept = [Bool](repeating: false, count: mask.count)
    let neighbours = [(-1, -1), (0, -1), (1, -1), (-1, 0), (1, 0), (-1, 1), (0, 1), (1, 1)]

    for start in mask.indices where mask[start] && !visited[start] {
        var queue = [start]
        var component = [Int]()
        visited[start] = true
        var cursor = 0
        while cursor < queue.count {
            let index = queue[cursor]
            cursor += 1
            component.append(index)
            let x = index % width
            let y = index / width
            for (dx, dy) in neighbours {
                let nx = x + dx
                let ny = y + dy
                guard nx >= 0, nx < width, ny >= 0, ny < height else { continue }
                let next = ny * width + nx
                if mask[next] && !visited[next] {
                    visited[next] = true
                    queue.append(next)
                }
            }
        }
        if component.contains(where: { edgeDistances[$0] <= edgeLimit }) {
            for index in component { kept[index] = true }
        }
    }
    return kept
}

guard CommandLine.arguments.count == 3 else {
    fputs("usage: derive_dark_assets.swift INPUT.png OUTPUT.png\n", stderr)
    exit(2)
}

let inputURL = URL(fileURLWithPath: CommandLine.arguments[1])
let outputURL = URL(fileURLWithPath: CommandLine.arguments[2])
let name = inputURL.deletingPathExtension().lastPathComponent

guard
    let source = CGImageSourceCreateWithURL(inputURL as CFURL, nil),
    let image = CGImageSourceCreateImageAtIndex(source, 0, nil)
else {
    fputs("cannot decode \(inputURL.path)\n", stderr)
    exit(3)
}

let width = image.width
let height = image.height
let count = width * height
var bytes = [UInt8](repeating: 0, count: count * 4)
guard let context = CGContext(
    data: &bytes,
    width: width,
    height: height,
    bitsPerComponent: 8,
    bytesPerRow: width * 4,
    space: CGColorSpaceCreateDeviceRGB(),
    bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue | CGBitmapInfo.byteOrder32Big.rawValue
) else {
    fputs("cannot create bitmap context\n", stderr)
    exit(4)
}
context.interpolationQuality = .none
context.draw(image, in: CGRect(x: 0, y: 0, width: width, height: height))

var original = [RGB](repeating: RGB(r: 0, g: 0, b: 0), count: count)
var adjusted = original
var alphas = [Double](repeating: 0, count: count)

for index in 0..<count {
    let offset = index * 4
    let alpha = Double(bytes[offset + 3]) / 255
    alphas[index] = alpha
    guard alpha > 0 else { continue }
    let sourceRGB = RGB(
        r: min(1, Double(bytes[offset]) / 255 / alpha),
        g: min(1, Double(bytes[offset + 1]) / 255 / alpha),
        b: min(1, Double(bytes[offset + 2]) / 255 / alpha)
    )
    original[index] = sourceRGB
    let sourceHSL = hsl(sourceRGB)
    adjusted[index] = rgb(
        h: sourceHSL.h,
        s: min(1, sourceHSL.s * 0.74),
        l: min(1, sourceHSL.l * 0.96)
    )
}

let modulatedOutline = hex(0x513A2B)
let darkOutline = hex(0xDFD5CD)
let modulatedCream = hex(0xEEDDC0)
let darkCream = hex(0xD9C7AC)
let modulatedWhite = hex(0xF5F5F5)
let pureWhite = hex(0xFFFFFF)

let outlineCandidates = adjusted.enumerated().map { index, colour in
    alphas[index] > 0.08 && distance(colour, modulatedOutline) <= 0.18
}
let edgeDistances = distanceFromTransparency(alphas: alphas, width: width, height: height)
let outlineMask: [Bool]
if name.hasPrefix("il_") {
    // AI 插画的外描边并非单一棕色；直接从 alpha 轮廓取一圈，避免叶片/毛发的
    // 内部深色线条被误判成外描边，也能在暗底上得到连续而不斑驳的轮廓。
    let edgeLimit = max(1, Int(Double(min(width, height)) * 0.018))
    outlineMask = alphas.indices.map { alphas[$0] > 0.08 && edgeDistances[$0] <= edgeLimit }
} else {
    outlineMask = connectedComponentsNearEdge(
        mask: outlineCandidates,
        edgeDistances: edgeDistances,
        width: width,
        height: height,
        edgeLimit: max(2, Int(Double(min(width, height)) * 0.06))
    )
}

for index in 0..<count where alphas[index] > 0 {
    if outlineMask[index] {
        adjusted[index] = darkOutline
    } else if distance(adjusted[index], modulatedCream) <= 0.10 {
        adjusted[index] = darkCream
    } else if distance(adjusted[index], modulatedWhite) <= 0.04 {
        adjusted[index] = pureWhite
    }
}

// ASSET_SPEC §4.3 的三个例外。都只改色，不改变 alpha 与任何轮廓像素。
if name == "ic_cat_other" {
    let otherFill = hex(0x8A7B6B)
    for index in 0..<count where alphas[index] > 0.08 && !outlineMask[index] {
        let sourceHSL = hsl(original[index])
        if sourceHSL.s < 0.50 && sourceHSL.l > 0.52 && sourceHSL.l < 0.94 {
            adjusted[index] = otherFill
        }
    }
}

if name == "il_func_hibernate" {
    let blanket = hex(0xE8D9BF)
    for index in 0..<count where alphas[index] > 0.08 && !outlineMask[index] {
        let sourceHSL = hsl(original[index])
        let y = index / width
        if y > height / 3 && sourceHSL.h >= 25 && sourceHSL.h <= 65 && sourceHSL.s < 0.42 && sourceHSL.l > 0.70 {
            adjusted[index] = blanket
        }
    }
}

if name == "il_scene_secret" {
    let hollow = hex(0x473D38)
    for index in 0..<count where alphas[index] > 0.08 && !outlineMask[index] {
        let sourceHSL = hsl(original[index])
        let x = index % width
        let y = index / width
        if x < Int(Double(width) * 0.58) && y > Int(Double(height) * 0.18) && sourceHSL.l < 0.30 && sourceHSL.s < 0.55 {
            adjusted[index] = hollow
        }
    }
}

for index in 0..<count {
    let offset = index * 4
    let alpha = alphas[index]
    bytes[offset] = UInt8((max(0, min(1, adjusted[index].r)) * alpha * 255).rounded())
    bytes[offset + 1] = UInt8((max(0, min(1, adjusted[index].g)) * alpha * 255).rounded())
    bytes[offset + 2] = UInt8((max(0, min(1, adjusted[index].b)) * alpha * 255).rounded())
    bytes[offset + 3] = UInt8((alpha * 255).rounded())
}

guard let outputImage = context.makeImage() else {
    fputs("cannot create output image\n", stderr)
    exit(5)
}
try FileManager.default.createDirectory(
    at: outputURL.deletingLastPathComponent(),
    withIntermediateDirectories: true
)
guard let destination = CGImageDestinationCreateWithURL(
    outputURL as CFURL,
    UTType.png.identifier as CFString,
    1,
    nil
) else {
    fputs("cannot create image destination\n", stderr)
    exit(6)
}
CGImageDestinationAddImage(destination, outputImage, nil)
guard CGImageDestinationFinalize(destination) else {
    fputs("cannot write \(outputURL.path)\n", stderr)
    exit(7)
}
