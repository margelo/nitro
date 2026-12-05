import { SwiftCxxBorrowedPointerType } from './types/SwiftCxxBorrowedPointerType.js'
import { SwiftCxxOptionalBorrowedPointerType } from './types/SwiftCxxOptionalBorrowedPointerType.js'
import { SwiftCxxOptionalOutPointerType } from './types/SwiftCxxOptionalOutPointerType.js'
import { SwiftCxxOutPointerType } from './types/SwiftCxxOutPointerType.js'
import { SwiftNamedType } from './types/SwiftNamedType.js'
import { SwiftOptionalType } from './types/SwiftOptionalType.js'
import type { SwiftType } from './types/SwiftType.js'

// TODO: Remove with the opaque C++ bridge once our minimum Xcode includes
// https://github.com/swiftlang/swift/pull/93321, which fixes https://github.com/swiftlang/swift/issues/93318.

function getStdOptional(type: SwiftType): SwiftOptionalType | undefined {
  const value = type instanceof SwiftNamedType ? type.type : type
  if (value instanceof SwiftOptionalType && value.cxxStorage === 'std') return value
  return undefined
}

/** The type that exported Swift functions and structs bridge for `type`. */
export function getCxxBridgeValueType(type: SwiftType): SwiftType {
  if (type instanceof SwiftOptionalType) return type.getCxxBridgeValueType()
  return type
}

/** Lends an opaque bridge value to an exported Swift function. */
export function createCxxBorrowedPointer(type: SwiftType): SwiftCxxBorrowedPointerType {
  const optional = getStdOptional(type)
  if (optional != null) return new SwiftCxxOptionalBorrowedPointerType(type, optional)
  return new SwiftCxxBorrowedPointerType(type)
}

/** Receives an opaque bridge value from an exported Swift function. */
export function createCxxOutPointer(type: SwiftType): SwiftCxxOutPointerType {
  const optional = getStdOptional(type)
  if (optional != null) return new SwiftCxxOptionalOutPointerType(type, optional)
  return new SwiftCxxOutPointerType(type)
}
