//
//  HybridClass.cpp
//  NitroModules
//
//  Created by Marc Rousavy on 07.08.24.
//

#include <NitroModules/CommonGlobals.hpp>
#include <NitroModules/HybridClass.hpp>
#include <NitroModules/JSICache.hpp>
#include <NitroModules/NitroDefines.hpp>
#include <NitroModules/NitroLogger.hpp>
#include <NitroModules/detail/RuntimeData.hpp>
#include <optional>

namespace margelo::nitro {

namespace {

  void defineMethod(jsi::Runtime& runtime, const jsi::Object& object, const std::string& name, const HybridFunction& method,
                    bool enumerable) {
    CommonGlobals::Object::defineProperty(runtime, object, name.c_str(),
                                          PlainPropertyDescriptor{
                                              .configurable = false,
                                              .enumerable = enumerable,
                                              .value = method.toJSFunction(runtime),
                                              .writable = false,
                                          });
  }

  void defineProperty(jsi::Runtime& runtime, const jsi::Object& object, const std::string& name, const HybridProperty& property,
                      bool enumerable) {
    if (property.setter.has_value()) {
      CommonGlobals::Object::defineProperty(runtime, object, name.c_str(),
                                            ComputedPropertyDescriptor{
                                                .configurable = false,
                                                .enumerable = enumerable,
                                                .get = property.getter.toJSFunction(runtime),
                                                .set = property.setter->toJSFunction(runtime),
                                            });
    } else {
      CommonGlobals::Object::defineProperty(runtime, object, name.c_str(),
                                            ComputedReadonlyPropertyDescriptor{
                                                .configurable = false,
                                                .enumerable = enumerable,
                                                .get = property.getter.toJSFunction(runtime),
                                            });
    }
  }

  // Hermes before meta/hermes@f027309 (such as react-native-macos 0.83's) and react-native-community/javascriptcore
  // throw "This function cannot be used as a constructor" for host functions. On those runtimes, `new` goes through a
  // plain JS function that calls the host function.
  // TODO: Remove once every supported Hermes includes https://github.com/meta/hermes/commit/f027309 and a
  // react-native-community/javascriptcore release includes the fix for
  // https://github.com/react-native-community/javascriptcore/issues/26 (fix PR:
  // https://github.com/react-native-community/javascriptcore/pull/27).
  struct HostConstructorSupport {
    // Empty when the runtime can construct host functions directly.
    std::optional<jsi::Function> wrapHostFunction;
  };

  static constexpr jsi::UUID HOST_CONSTRUCTOR_SUPPORT_UUID{0x5b0f3c1e, 0x2d4a, 0x4e8b, 0x9c61, 0x7a3e5f2b8d14};

  HostConstructorSupport createHostConstructorSupport(jsi::Runtime& runtime) {
    jsi::Function probe = jsi::Function::createFromHostFunction(
        runtime, jsi::PropNameID::forAscii(runtime, "probe"), 0,
        [](jsi::Runtime& runtime, const jsi::Value&, const jsi::Value*, size_t) -> jsi::Value { return jsi::Object(runtime); });
    // JSI's callAsConstructor() skips the constructor check that JS `new` applies, so ask Reflect.construct() instead.
    jsi::Function construct = runtime.global().getPropertyAsObject(runtime, "Reflect").getPropertyAsFunction(runtime, "construct");
    try {
      construct.call(runtime, std::move(probe), jsi::Array(runtime, 0));
      return HostConstructorSupport{};
    } catch (const std::exception& error) {
      // The JSI library that threw may have its own copy of jsi::JSError's type info, so catch the std::exception base.
      Logger::log(LogLevel::Info, "HybridClass", "Wrapping HybridClass constructors in JS because host functions are not constructible: %s",
                  error.what());
    }
    auto source = std::make_shared<jsi::StringBuffer>(R"((function (hostFunction, name, length) {
  const constructor = function () { return hostFunction.apply(this, arguments); };
  Object.defineProperty(constructor, "name", { value: name });
  Object.defineProperty(constructor, "length", { value: length });
  return constructor;
}))");
    jsi::Function wrapHostFunction = runtime.evaluateJavaScript(source, "NitroHostConstructor.js").asObject(runtime).asFunction(runtime);
    return HostConstructorSupport{.wrapHostFunction = std::move(wrapHostFunction)};
  }

  jsi::Function createConstructorFunction(jsi::Runtime& runtime, const std::string& name, size_t argumentCount,
                                          jsi::HostFunctionType&& constructor) {
    auto hostFunction = jsi::Function::createFromHostFunction(runtime, jsi::PropNameID::forAscii(runtime, name),
                                                              static_cast<unsigned int>(argumentCount), std::move(constructor));
    const HostConstructorSupport& support = detail::RuntimeData::getOrCreate(runtime, HOST_CONSTRUCTOR_SUPPORT_UUID,
                                                                             [&runtime] { return createHostConstructorSupport(runtime); });
    if (!support.wrapHostFunction.has_value()) [[likely]] {
      return hostFunction;
    }
    return support.wrapHostFunction
        ->call(runtime, std::move(hostFunction), jsi::String::createFromUtf8(runtime, name), static_cast<double>(argumentCount))
        .asObject(runtime)
        .asFunction(runtime);
  }

} // namespace

const JSClass& HybridClass::getOrCreateJSClass(jsi::Runtime& runtime) const {
  // 1. Reuse both objects from this Runtime's cache.
  JSICache& cache = JSICache::getOrCreateCache(runtime);
  const JSClass* cached = cache.getClass(getId());
  if (cached != nullptr) {
    return *cached;
  }

  // 2. Materialize the base first, then create this type's instance prototype.
  Logger::log(LogLevel::Info, "HybridClass", "Creating new JS prototype for \"%s\"...", _name.c_str());
  const JSClass* base = _base != nullptr ? &_base->getOrCreateJSClass(runtime) : nullptr;
  jsi::Object prototypeObject = base != nullptr ? jsi::Object::create(runtime, jsi::Value(runtime, base->prototype)) : jsi::Object(runtime);

  // 3. Add all Hybrid Methods and Properties to the Prototype (shared across instances)
  for (const auto& [name, method] : getMethods()) {
    defineMethod(runtime, prototypeObject, name, method, true);
  }
  for (const auto& [name, property] : getProperties()) {
    defineProperty(runtime, prototypeObject, name, property, true);
  }

  // 4. In DEBUG, add a __type info to the prototype object.
#ifdef NITRO_DEBUG
  std::string prototypeName = "Prototype<" + _name + ">";
  CommonGlobals::Object::defineProperty(runtime, prototypeObject, "__type",
                                        PlainPropertyDescriptor{
                                            .configurable = false,
                                            .enumerable = true,
                                            .value = jsi::String::createFromAscii(runtime, prototypeName),
                                            .writable = false,
                                        });
#endif

  // 5. Create the constructor function.
  jsi::HostFunctionType constructor;
  size_t argumentCount = 0;
  if (_constructor.has_value()) {
    constructor = _constructor->getHostFunction();
    argumentCount = _constructor->getParamCount();
  } else {
    constructor = [name = _name](jsi::Runtime& runtime, const jsi::Value&, const jsi::Value*, size_t) -> jsi::Value {
      throw jsi::JSError(runtime, "HybridClass \"" + name + "\" has no public constructor.");
    };
  }
  jsi::Function constructorFunction = createConstructorFunction(runtime, _name, argumentCount, std::move(constructor));

  // 6. Set the constructor's prototype to the base constructor to inherit static methods and properties.
  if (base != nullptr) {
    constructorFunction.setPrototype(runtime, jsi::Value(runtime, base->constructor));
  }

  // 7. Add all static Hybrid Methods and Properties to the Constructor (static)
  for (const auto& [name, method] : _staticMethods) {
    defineMethod(runtime, constructorFunction, name, method, false);
  }
  for (const auto& [name, property] : _staticProperties) {
    defineProperty(runtime, constructorFunction, name, property, false);
  }

  // 8. Link .prototype and .constructor for JavaScript.
  CommonGlobals::Object::defineProperty(runtime, constructorFunction, "prototype",
                                        PlainPropertyDescriptor{
                                            .configurable = false,
                                            .enumerable = false,
                                            .value = jsi::Value(runtime, prototypeObject),
                                            .writable = false,
                                        });
  CommonGlobals::Object::defineProperty(runtime, prototypeObject, "constructor",
                                        PlainPropertyDescriptor{
                                            .configurable = false,
                                            .enumerable = false,
                                            .value = jsi::Value(runtime, constructorFunction),
                                            .writable = false,
                                        });

  // 9. Freeze the completed instance prototype in debug builds.
#ifdef NITRO_DEBUG
  CommonGlobals::Object::freeze(runtime, prototypeObject);
#endif

  // 10. Publish one complete cache entry. Its references stay valid until Runtime teardown.
  return cache.setClass(getId(), JSClass{std::move(prototypeObject), std::move(constructorFunction)});
}

} // namespace margelo::nitro
