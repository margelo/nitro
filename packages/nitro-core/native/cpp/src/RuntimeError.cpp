#include <NitroModules/NitroTypeInfo.hpp>
#include <NitroModules/RuntimeError.hpp>
#include <stdexcept>

namespace margelo::nitro {

std::exception_ptr makeException(const std::string& message) {
  // Compile this with the C++ deployment target. Inlining it into Swift can reference iOS 18-only libc++ symbols.
  // https://github.com/margelo/nitro/issues/1652
  return std::make_exception_ptr(std::runtime_error(message));
}

std::string getExceptionMessage(const std::exception_ptr& exception) {
  if (exception == nullptr) [[unlikely]] {
    throw std::runtime_error("Cannot get error message of a nullptr exception_ptr!");
  }

  try {
    std::rethrow_exception(exception);
  } catch (const std::exception& error) {
    return error.what();
  } catch (...) {
    std::string errorName = TypeInfo::getCurrentExceptionName();
    return "Unknown " + errorName + " exception";
  }
}

} // namespace margelo::nitro
