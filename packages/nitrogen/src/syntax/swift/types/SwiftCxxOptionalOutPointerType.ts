import type { Language } from '../../../getPlatformSpecs.js'
import { indent } from '../../../utils.js'
import type { SourceImport } from '../../SourceFile.js'
import { SwiftCxxOutPointerType } from './SwiftCxxOutPointerType.js'
import type { AllocateOptions } from './SwiftOutPointerType.js'
import type { SwiftOptionalType } from './SwiftOptionalType.js'
import type { SwiftType } from './SwiftType.js'

/**
 * Points to a C++ SwiftResultConsumer that fills a std::optional. Swift lends the
 * value of a non-empty optional to it and does not call it for an empty one.
 * TODO: Remove once our minimum Xcode includes https://github.com/swiftlang/swift/pull/93321,
 * which fixes https://github.com/swiftlang/swift/issues/93318.
 */
export class SwiftCxxOptionalOutPointerType extends SwiftCxxOutPointerType {
  constructor(
    pointee: SwiftType,
    readonly optional: SwiftOptionalType
  ) {
    super(pointee)
  }

  private get cppWrappingType(): string {
    return this.optional.wrappingType.getCode('c++', { context: 'type-argument' })
  }

  override initialize(language: 'swift' | 'c++', pointer: string, value: string): string {
    switch (language) {
      case 'swift':
        return `
if let value = (${value}) {
  withUnsafePointer(to: value) { valuePointer in
    margelo.nitro.SwiftResultConsumer.consume(UnsafeRawPointer(${pointer}), UnsafeRawPointer(valuePointer))
  }
}
`.trim()
      case 'c++':
        throw new Error('A std::optional out pointer only returns values from Swift to C++.')
    }
  }

  override allocate(language: 'swift' | 'c++', { storage, body }: AllocateOptions): string {
    switch (language) {
      case 'swift':
        throw new Error('A std::optional out pointer only returns values from Swift to C++.')
      case 'c++': {
        const pointerType = this.getCode('c++', { context: 'value' })
        return `
receiveCxxOptional<${this.cppWrappingType}>([&](${pointerType} ${storage}) {
  ${indent(body(storage), '  ')}
})
`.trim()
      }
    }
  }

  override tryAllocate(storage: string, invocation: string): string {
    const pointerType = this.getCode('c++', { context: 'value' })
    return `
tryReceiveCxxOptional<${this.cppWrappingType}>([&](${pointerType} ${storage}) {
  return ${indent(invocation, '  ')};
})
`.trim()
  }

  /** Swift calls the consumer through its C++ declaration. */
  override getRequiredImports(language?: Language): SourceImport[] {
    switch (language) {
      case 'swift':
        return [{ language: language, name: 'NitroModulesAppleCxx', access: 'internal' }]
      default:
        return []
    }
  }
}
