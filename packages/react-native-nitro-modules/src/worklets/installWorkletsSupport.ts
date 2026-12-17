import type { HybridObject, NitroModulesProxy } from 'nitro-core'
import { NitroModules } from 'nitro-core'

declare global {
  /**
   * The unboxed `NitroModulesProxy` of the current Runtime, kept by `determine()` and `pack()`.
   */
  var __nitroWorkletsProxy: NitroModulesProxy | undefined
}

export function installWorkletsSupport() {
  try {
    const { registerCustomSerializable } = require('react-native-worklets') as typeof import('react-native-worklets')

    const boxedNitroProxy = NitroModules.box(NitroModules)
    // Worklets calls determine() for every non-plain object it sends to another Runtime,
    // so unbox the proxy once per Runtime instead of on every call.
    const getNitroProxy = (): NitroModulesProxy => {
      'worklet'
      let proxy = globalThis.__nitroWorkletsProxy
      if (proxy == null) {
        proxy = boxedNitroProxy.unbox()
        globalThis.__nitroWorkletsProxy = proxy
      }
      return proxy
    }
    registerCustomSerializable({
      name: 'nitro.HybridObject',
      determine(value): value is HybridObject {
        'worklet'
        // Every HybridObject has equals() and dispose(), so anything without them
        // (like a class instance) needs no native call.
        if (!('equals' in value) || typeof value.equals !== 'function') return false
        if (!('dispose' in value) || typeof value.dispose !== 'function') return false
        return getNitroProxy().isHybridObject(value)
      },
      pack(value) {
        'worklet'
        return getNitroProxy().box(value)
      },
      unpack(value) {
        'worklet'
        return value.unbox()
      },
    })
  } catch {
    // react-native-worklets not installed.
  }
}
