//
//  JSICompat.hpp
//  NitroModules
//

#pragma once

#include <jsi/jsi.h>
#include <memory>
#include <string>

namespace margelo::nitro::detail {

namespace jsi = facebook::jsi;

// React Native 0.86 added `Runtime::createError`, `Array::push` and `ArrayBuffer::tryGetMutableBuffer`.
// Out-of-tree platforms such as react-native-macos 0.83 still ship older JSI headers,
// and JSI has no version macro, so these helpers detect the APIs on the (dependent) JSI types instead.
// The template parameters keep the unused branch from being compiled against the other JSI version.
// TODO: Remove once every supported React Native platform ships JSI from React Native 0.86 or newer.

/** Creates a JS `Error` with the given message. */
template <typename Runtime = jsi::Runtime>
jsi::Value createJSError(Runtime& runtime, const std::string& message) {
  if constexpr (requires { runtime.createError(jsi::String::createFromUtf8(runtime, message)); }) {
    return runtime.createError(jsi::String::createFromUtf8(runtime, message));
  } else {
    return jsi::Value(runtime, jsi::JSError(runtime, message).value());
  }
}

/** Creates a JS Array that holds the given values, moving them into it. */
template <typename Array = jsi::Array>
Array createJSArray(jsi::Runtime& runtime, jsi::Value* values, size_t size) {
  if constexpr (requires(Array array) { array.push(runtime, static_cast<const jsi::Value*>(values), size); }) {
    Array array(runtime, 0);
    // A const pointer selects the buffer overload instead of the variadic push overload.
    array.push(runtime, static_cast<const jsi::Value*>(values), size);
    return array;
  } else {
    Array array(runtime, size);
    for (size_t i = 0; i < size; ++i) {
      array.setValueAtIndex(runtime, i, std::move(values[i]));
    }
    return array;
  }
}

/** Returns the native buffer behind a JS ArrayBuffer if the runtime exposes one, otherwise `nullptr`. */
template <typename ArrayBuffer = jsi::ArrayBuffer>
std::shared_ptr<jsi::MutableBuffer> tryGetMutableBuffer(jsi::Runtime& runtime, const ArrayBuffer& arrayBuffer) {
  if constexpr (requires { arrayBuffer.tryGetMutableBuffer(runtime); }) {
    return arrayBuffer.tryGetMutableBuffer(runtime);
  } else {
    return nullptr;
  }
}

} // namespace margelo::nitro::detail
