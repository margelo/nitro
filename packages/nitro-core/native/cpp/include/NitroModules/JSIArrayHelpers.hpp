#pragma once

#include <NitroModules/detail/JSICompat.hpp>
#include <array>
#include <jsi/jsi.h>
#include <vector>

namespace margelo::nitro {

namespace jsi = facebook::jsi;

/** Convert each element and append all values with one push, using stack storage for small arrays. */
template <typename Convert>
jsi::Array createJSIArray(jsi::Runtime& runtime, size_t size, Convert convert) {
  if (size == 0) {
    return jsi::Array(runtime, 0);
  }
  constexpr size_t inlineCapacity = 8;
  if (size <= inlineCapacity) {
    std::array<jsi::Value, inlineCapacity> values;
    for (size_t i = 0; i < size; ++i) {
      values[i] = convert(i);
    }
    return detail::createJSArray(runtime, values.data(), size);
  }
  std::vector<jsi::Value> values;
  values.reserve(size);
  for (size_t i = 0; i < size; ++i) {
    values.emplace_back(convert(i));
  }
  return detail::createJSArray(runtime, values.data(), size);
}

/** Accept empty arrays; check only the first element to keep union selection inexpensive. */
template <typename CanConvertElement>
bool canConvertJSIArray(jsi::Runtime& runtime, const jsi::Value& value, CanConvertElement canConvertElement) {
  if (!value.isObject()) {
    return false;
  }
  auto object = value.getObject(runtime);
  if (!object.isArray(runtime)) {
    return false;
  }
  auto array = object.getArray(runtime);
  return array.size(runtime) == 0 || canConvertElement(array.getValueAtIndex(runtime, 0));
}

} // namespace margelo::nitro
