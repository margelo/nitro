import NitroModules
import NitroTestExternal

class HybridSomeExternalObjectChild: HybridSomeExternalObjectChildSpec {
  var numberCallback: any Callback<Double, Void> = .native { _ in }

  required init(numberCallback: (any Callback<Double, Void>)?) throws {
    try super.init()
    if let numberCallback {
      self.numberCallback = numberCallback
    }
  }

  var childValue: Double {
    return 42
  }

  func getValue() throws -> String {
    return "Hello from SomeExternalObjectChild!"
  }

  func createOptionalPrimitivesHolder(
    optionalNumber: Double?, optionalBoolean: Bool?, optionalUInt64: UInt64?, optionalInt64: Int64?
  ) -> OptionalPrimitivesHolder {
    return OptionalPrimitivesHolder(
      optionalNumber: optionalNumber,
      optionalBoolean: optionalBoolean,
      optionalUInt64: optionalUInt64,
      optionalInt64: optionalInt64
    )
  }
}
