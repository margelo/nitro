import type { Language } from '../../../getPlatformSpecs.js'
import type { GetCodeOptions } from '../../types/Type.js'
import type { BorrowOptions } from './SwiftBorrowedPointerType.js'
import { SwiftCxxBorrowedPointerType } from './SwiftCxxBorrowedPointerType.js'
import type { SwiftOptionalType } from './SwiftOptionalType.js'
import type { SwiftType } from './SwiftType.js'

/**
 * Borrows the value of a C++ std::optional, or passes null when it is empty.
 * TODO: Remove once our minimum Xcode includes https://github.com/swiftlang/swift/pull/93321,
 * which fixes https://github.com/swiftlang/swift/issues/93318.
 */
export class SwiftCxxOptionalBorrowedPointerType extends SwiftCxxBorrowedPointerType {
  constructor(
    pointee: SwiftType,
    readonly optional: SwiftOptionalType
  ) {
    super(pointee)
  }

  override address(value: string): string {
    return `${value}.has_value() ? std::addressof(*${value}) : nullptr`
  }

  override load(language: 'swift' | 'c++', pointer: string): string {
    switch (language) {
      case 'swift': {
        const type = this.optional.wrappingType.getCode(language, { context: 'type-argument' })
        return `${pointer}.map { $0.load(as: ${type}.self) }`
      }
      case 'c++':
        throw new Error('A std::optional borrowed pointer only passes values from C++ to Swift.')
    }
  }

  override borrow(language: 'swift' | 'c++', options: BorrowOptions): string {
    switch (language) {
      case 'swift':
        throw new Error('A std::optional borrowed pointer only passes values from C++ to Swift.')
      case 'c++':
        return super.borrow(language, options)
    }
  }

  override getCode(language: Language, options: GetCodeOptions): string {
    switch (language) {
      case 'c++':
        switch (options.context) {
          case 'value':
          case 'type-argument':
            return 'const void*'
          default:
            return 'const void* NULLABLE'
        }
      case 'swift':
        return 'UnsafeRawPointer?'
      default:
        return super.getCode(language, options)
    }
  }
}
