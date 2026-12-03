//
//  GlobalErrorHandler.hpp
//  NitroModules
//
//  Created by Marc Rousavy on 14.10.26.
//

#pragma once

#include <NitroModules/NitroDefines.hpp>
#include <exception>
#include <functional>

namespace margelo::nitro {

/**
 * Where an error reported to the `GlobalErrorHandler` happened.
 */
enum class ErrorSource {
  /**
   * A JS callback that was called asynchronously, without a caller waiting for its result.
   */
  JSCallback SWIFT_NAME(jsCallback),
  /**
   * A native callback that was called without a caller waiting for its result.
   */
  NativeCallback SWIFT_NAME(nativeCallback),
  /**
   * A JS microtask, e.g. a Promise continuation, that ran after a native call into JS.
   */
  Microtask SWIFT_NAME(microtask),
  /**
   * A `setTimeout` or `setInterval` callback.
   */
  Timer SWIFT_NAME(timer),
  /**
   * A `requestAnimationFrame` callback.
   */
  AnimationFrame SWIFT_NAME(animationFrame),
  /**
   * A callback for a UI event, e.g. a key press or a finished view controller presentation.
   */
  UICallback SWIFT_NAME(uiCallback),
} CLOSED_ENUM;

/**
 * Receives errors that cannot be delivered to JS, for example because nobody
 * awaits the call that threw.
 *
 * By default, errors reported here are logged in debug builds. A host can receive them instead with
 * `setHandler`, for example to pass them to a JS error handler.
 */
class GlobalErrorHandler final {
private:
  GlobalErrorHandler() = delete;

public:
  using Handler = std::function<void(ErrorSource source, const std::exception_ptr& error)>;

  /**
   * Sets the function that receives every reported error, replacing the default logging.
   * Pass `nullptr` to restore the default.
   *
   * The handler can be called on any thread, including from `catch` blocks and destructors, and on several
   * threads at once, so it must synchronize any state it shares.
   * If it throws, the original error is logged in debug builds and dropped.
   */
  static void setHandler(Handler handler);

  /**
   * Reports the given `error` that happened in the given `source`.
   *
   * This never throws, so it is safe to call from `catch` blocks and destructors.
   */
  static void reportError(ErrorSource source, std::exception_ptr error) noexcept;

private:
  static constexpr auto TAG = "GlobalErrorHandler";
};

} // namespace margelo::nitro
