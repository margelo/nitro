//
//  GlobalErrorHandler.cpp
//  NitroModules
//
//  Created by Marc Rousavy on 14.10.26.
//

#include <NitroModules/GlobalErrorHandler.hpp>
#include <NitroModules/NitroDefines.hpp>
#include <NitroModules/NitroLogger.hpp>
#include <NitroModules/NitroTypeInfo.hpp>
#include <memory>
#include <mutex>
#include <string>

namespace margelo::nitro {

#ifdef NITRO_DEBUG
static const char* getSourceDescription(ErrorSource source) {
  switch (source) {
    case ErrorSource::JSCallback:
      return "A JS callback";
    case ErrorSource::NativeCallback:
      return "A native callback";
    case ErrorSource::Microtask:
      return "A microtask";
    case ErrorSource::Timer:
      return "A timer";
    case ErrorSource::AnimationFrame:
      return "An animation frame callback";
    case ErrorSource::UICallback:
      return "A UI callback";
  }
  return "Unknown source";
}

static std::string getErrorMessage(const std::exception_ptr& error) {
  if (error == nullptr) [[unlikely]] {
    return "null exception_ptr";
  }
  try {
    std::rethrow_exception(error);
  } catch (const std::exception& exception) {
    return exception.what();
  } catch (...) {
    // Some unknown exception was thrown - maybe an Objective-C error?
    return "Unknown " + TypeInfo::getCurrentExceptionName() + " error.";
  }
}
#endif

namespace {
  // These live for the whole process. Errors can be reported during static destruction, so the handler must
  // not be destroyed with the other statics while a report could still read it.
  struct HandlerSlot {
    std::mutex mutex;
    std::shared_ptr<const GlobalErrorHandler::Handler> handler;
  };

  HandlerSlot& handlerSlot() {
    static auto* slot = new HandlerSlot();
    return *slot;
  }
} // namespace

void GlobalErrorHandler::setHandler(Handler newHandler) {
  auto swapped = newHandler == nullptr ? nullptr : std::make_shared<const Handler>(std::move(newHandler));
  auto& slot = handlerSlot();
  {
    std::lock_guard lock(slot.mutex);
    slot.handler.swap(swapped);
  }
  // `swapped` now holds the old handler. It is destroyed here, after unlocking, because a destructor of
  // something it captured may report an error, which takes the lock again.
}

void GlobalErrorHandler::reportError([[maybe_unused]] ErrorSource source, [[maybe_unused]] std::exception_ptr error) noexcept {
  std::shared_ptr<const Handler> current;
  {
    auto& slot = handlerSlot();
    std::lock_guard lock(slot.mutex);
    current = slot.handler;
  }
  if (current != nullptr) {
    try {
      (*current)(source, error);
      return;
    } catch (...) {
      // The handler failed. Log the original error below instead.
    }
  }
#ifdef NITRO_DEBUG
  try {
    std::string message = getErrorMessage(error);
    Logger::log(LogLevel::Error, TAG, "%s threw an error: %s", getSourceDescription(source), message.c_str());
  } catch (...) {
    // Formatting or logging failed (e.g. out of memory) - there is nothing else we can do here.
  }
#endif
}

} // namespace margelo::nitro
