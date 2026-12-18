package com.margelo.nitro.test

import android.hardware.HardwareBuffer
import android.util.Log
import androidx.annotation.Keep
import com.facebook.proguard.annotations.DoNotStrip
import com.margelo.nitro.core.AnyJSON
import com.margelo.nitro.core.ArrayBuffer
import com.margelo.nitro.core.Callback
import com.margelo.nitro.core.NullType
import com.margelo.nitro.core.Promise
import com.margelo.nitro.core.callAndForget
import com.margelo.nitro.core.callAsync
import com.margelo.nitro.core.callSync
import com.margelo.nitro.core.decode
import com.margelo.nitro.core.encode
import com.margelo.nitro.core.invoke
import com.margelo.nitro.core.resolved
import com.margelo.nitro.test.external.HybridSharedSpecializationsSpec
import com.margelo.nitro.test.external.HybridSomeExternalObjectSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.math.BigDecimal

@Keep
@DoNotStrip
class HybridTestObjectKotlin : HybridTestObjectSwiftKotlinSpec() {
  private var pendingPromise: Promise<Double>? = null

  companion object : HybridTestObjectSwiftKotlinSpec.Companion {
    override fun constructor(): HybridTestObjectKotlin = HybridTestObjectKotlin()

    override val readonlyNumber: Double = 42.0

    @Volatile override var sharedNumber: Double = 0.0

    override fun staticAdd(
      a: Double,
      b: Double,
    ): Double = a + b

    override fun staticNegate(value: Boolean): Boolean = !value

    override fun staticConcat(
      a: String,
      b: String,
    ): String = a + b

    override fun staticBouncePoint(point: StaticPoint): StaticPoint = point

    override fun staticThrow(message: String): Unit = throw Error(message)

    private val promiseScope = CoroutineScope(Dispatchers.Default)
    private val jsonObjectSerializer = MapSerializer(String.serializer(), JsonElement.serializer())
  }

  private var computedValueStorage: Double = 0.0
  override var computedValue: Double
    get() = computedValueStorage * 2
    set(value) {
      computedValueStorage = value + 1
    }

  override var numberValue: Double = 0.0
  override var boolValue: Boolean = false
  override var stringValue: String = ""
  override val memorySize: Long
    get() = stringValue.length.toLong()
  override var int64Value: Long = 0L
  override var uint64Value: ULong = 0u
  override var optionalString: String? = null
  override var stringOrUndefined: String? = null
  override var nullValue: NullType = NullType.NULL
  override var stringOrNull: Variant_NullType_String = Variant_NullType_String.create(NullType.NULL)
  override var optionalHybrid: HybridTestObjectSwiftKotlinSpec? = null
  override val thisObject: HybridTestObjectSwiftKotlinSpec
    get() = this
  override var someVariant: Variant_Double_String = Variant_Double_String.create(55.05)
  override var optionalArray: Array<String>? = null
  override var optionalEnum: Powertrain? = null
  override var optionalOldEnum: OldEnum? = null
  override var optionalEnumPlusOne: TruckPowertrain? = null
  override var optionalCallback: Callback<(value: Double) -> Unit>? = null

  override val hasBoolean = false
  override val isBoolean = false
  override var hasBooleanWritable = false
  override var isBooleanWritable = false
  override var isolatedBoolean = false
  override var isTextValue = ""

  override fun simpleFunc() {
    // do nothing
  }

  override fun addNumbers(
    a: Double,
    b: Double,
  ): Double {
    return a + b
  }

  override fun addStrings(
    a: String,
    b: String,
  ): String {
    return a + b
  }

  override fun multipleArguments(
    num: Double,
    str: String,
    boo: Boolean,
  ) {
    Log.i(TAG, "Arguments received! num: $num | str: $str | boo: $boo")
  }

  override fun bounceNull(value: NullType): NullType {
    return value
  }

  override fun bounceStrings(array: Array<String>): Array<String> {
    return array
  }

  override fun bounceNumbers(array: DoubleArray): DoubleArray {
    return array
  }

  override fun bounceStructs(array: Array<Person>): Array<Person> {
    return array
  }

  override fun bounceNestedArray(array: Array<Array<Person>>): Array<Array<Person>> {
    return array
  }

  override fun bouncePartialStruct(person: PartialPerson): PartialPerson {
    return person
  }

  override fun sumUpAllPassengers(cars: Array<Car>): String {
    val strings =
      cars.flatMap { car ->
        return@flatMap car.passengers.map { passenger ->
          val ageString = stringify(passenger.age)
          return@map "${passenger.name} ($ageString)"
        }
      }
    return strings.joinToString(separator = ", ")
  }

  override fun bounceEnums(array: Array<Powertrain>): Array<Powertrain> {
    return array
  }

  override fun complexEnumCallback(
    array: Array<Powertrain>,
    callback: Callback<(array: Array<Powertrain>) -> Unit>,
  ) {
    callback(array)
  }

  override fun callEnumArrayCallback(
    array: Array<Powertrain>,
    callback: Callback<(array: Array<Powertrain>) -> Array<Powertrain>>,
  ): Array<Powertrain> {
    return callback.callSync(array)
  }

  override fun getEnumArrayCallback(): Callback<(array: Array<Powertrain>) -> Array<Powertrain>> {
    return Callback.native { array -> array }
  }

  override fun callEnumArrayPromiseCallback(callback: Callback<() -> Promise<Array<Powertrain>>>): Promise<Array<Powertrain>> {
    return Promise.async {
      callback().await().await()
    }
  }

  override fun awaitEnumArrayPromise(promise: Promise<Array<Powertrain>>): Promise<Array<Powertrain>> {
    return Promise.async {
      return@async promise.await()
    }
  }

  override fun callNestedStructCallback(
    value: Array<Array<Person?>>,
    callback: Callback<(value: Array<Array<Person?>>) -> Array<Array<Person?>>>,
  ): Array<Array<Person?>> {
    return callback.callSync(value)
  }

  override fun bounceUnsignedArray(array: Array<ULong>): Array<ULong> {
    return array
  }

  override fun bounceNestedUnsignedArray(array: Array<Array<ULong>>): Array<Array<ULong>> {
    return array
  }

  override fun bounceOptionalUnsignedArray(array: Array<ULong>?): Array<ULong>? {
    return array
  }

  override fun bounceUnsignedArrayAsync(array: Array<ULong>): Promise<Array<ULong>> {
    return Promise.async {
      return@async array
    }
  }

  override fun callUnsignedArrayCallback(
    array: Array<ULong>,
    callback: Callback<(array: Array<ULong>) -> Array<ULong>>,
  ): Array<ULong> {
    return callback.callSync(array)
  }

  override fun bounceUnsignedVariant(variant: Variant_ULong_String): Variant_ULong_String {
    // Rebuild the case so it goes through the public ULong constructor.
    return when (variant) {
      is Variant_ULong_String.First -> Variant_ULong_String.First(variant.value)
      is Variant_ULong_String.Second -> Variant_ULong_String.Second(variant.value)
    }
  }

  override fun bounceUnsignedArrayVariant(variant: Variant_Array_ULong__String): Variant_Array_ULong__String {
    return variant.match(
      { array -> Variant_Array_ULong__String.create(array) },
      { string -> Variant_Array_ULong__String.create(string) },
    )
  }

  override fun bounceUnsignedMap(map: Map<String, ULong>): Map<String, ULong> {
    return map
  }

  override fun bounceUnsignedArrayMap(map: Map<String, Array<ULong>>): Map<String, Array<ULong>> {
    return map
  }

  override fun bounceUnsignedAsync(value: ULong): Promise<ULong> {
    return Promise.async {
      return@async value
    }
  }

  override fun callUnsignedCallbackAsync(
    value: ULong,
    callback: Callback<(value: ULong) -> ULong>,
  ): Promise<ULong> {
    return callback.callAsync(value)
  }

  override fun callUnsignedArrayCallbackAsync(
    array: Array<ULong>,
    callback: Callback<(array: Array<ULong>) -> Array<ULong>>,
  ): Promise<Array<ULong>> {
    return callback.callAsync(array)
  }

  override fun bounceNestedUnsignedArrayAsync(array: Array<Array<ULong>>): Promise<Array<Array<ULong>>> {
    return Promise.async {
      return@async array
    }
  }

  override fun callNestedUnsignedArrayCallback(
    array: Array<Array<ULong>>,
    callback: Callback<(array: Array<Array<ULong>>) -> Array<Array<ULong>>>,
  ): Array<Array<ULong>> {
    return callback.callSync(array)
  }

  override fun bounceHybridObjects(array: Array<HybridChildSpec>): Array<HybridChildSpec> {
    return array
  }

  override fun bounceFunctions(functions: Array<Callback<() -> Unit>>): Array<Callback<() -> Unit>> {
    return functions
  }

  override fun bounceMaps(maps: Array<AnyJSON>): Array<AnyJSON> {
    return maps
  }

  override fun bouncePromises(promises: Array<Promise<Double>>): Array<Promise<Double>> {
    return promises
  }

  override fun bounceArrayBuffers(arrayBuffers: Array<ArrayBuffer>): Array<ArrayBuffer> {
    return arrayBuffers
  }

  override fun bounceOptionals(
    strings: Array<String?>,
    arrayBuffers: Array<ArrayBuffer?>,
  ): Array<String?> {
    return strings
  }

  override fun bounceNulls(strings: Array<Variant_NullType_String>): Array<Variant_NullType_String> {
    return strings
  }

  override fun bounceOptionalNulls(strings: Array<Variant_NullType_String?>): Array<Variant_NullType_String?> {
    return strings
  }

  override fun createMap(): AnyJSON {
    val values = listOf(JsonPrimitive(numberValue), JsonPrimitive(boolValue), JsonPrimitive(stringValue), JsonPrimitive(int64Value))
    val objectValue =
      buildJsonObject {
        put("number", JsonPrimitive(numberValue))
        put("bool", JsonPrimitive(boolValue))
        put("string", JsonPrimitive(stringValue))
        put("int64", JsonPrimitive(int64Value))
        put("null", JsonNull)
        put("array", JsonArray(values + listOf(JsonArray(values))))
      }
    val map =
      buildJsonObject {
        put("number", JsonPrimitive(numberValue))
        put("bool", JsonPrimitive(boolValue))
        put("string", JsonPrimitive(stringValue))
        put("int64", JsonPrimitive(int64Value))
        put("null", JsonNull)
        put("array", JsonArray(values))
        put("object", objectValue)
      }
    return AnyJSON.encode(map)
  }

  override fun getMapKeys(map: AnyJSON): Array<String> {
    return map.decode<JsonObject>().keys.toTypedArray()
  }

  override fun mergeMaps(
    a: AnyJSON,
    b: AnyJSON,
  ): AnyJSON {
    val result = a.decode(jsonObjectSerializer) + b.decode(jsonObjectSerializer)
    return AnyJSON.encode(jsonObjectSerializer, result)
  }

  override fun copyAnyMap(map: AnyJSON): AnyJSON {
    return AnyJSON(map.stringRepresentation)
  }

  override fun mapRoundtrip(map: AnyJSON): AnyJSON {
    val value = map.decode<JsonElement>()
    return AnyJSON.encode(value)
  }

  override fun funcThatThrows(): Double {
    throw Error("This function will only work after sacrificing seven lambs!")
  }

  override fun funcThatThrowsBeforePromise(): Promise<Unit> {
    throw Error("This function will only work after sacrificing eight lambs!")
  }

  override fun throwError(error: Throwable) {
    throw error
  }

  override fun tryOptionalParams(
    num: Double,
    boo: Boolean,
    str: String?,
  ): String {
    return str ?: "value omitted!"
  }

  override fun tryMiddleParam(
    num: Double,
    boo: Boolean?,
    str: String,
  ): String {
    return str
  }

  override fun tryOptionalEnum(value: Powertrain?): Powertrain? {
    return value
  }

  override fun tryTrailingOptional(
    num: Double,
    str: String,
    boo: Boolean?,
  ): Boolean {
    return boo ?: false
  }

  override fun parseTruckPowertrain(value: String): TruckPowertrain? {
    return TruckPowertrain.fromString(value)
  }

  override fun stringifyTruckPowertrain(value: TruckPowertrain): String {
    return value.stringValue
  }

  override fun bouncePowertrainOrNull(value: Variant_NullType_Powertrain): Variant_NullType_Powertrain {
    return value
  }

  override fun bounceMap(map: Map<String, Variant_Boolean_Double>): Map<String, Variant_Boolean_Double> {
    return map
  }

  override fun bounceSimpleMap(map: Map<String, Double>): Map<String, Double> {
    return map
  }

  override fun bounceOptionalMap(map: Map<String, String?>): Map<String, String?> {
    return map
  }

  override fun bounceNullMap(map: Map<String, Variant_NullType_String>): Map<String, Variant_NullType_String> {
    return map
  }

  override fun bounceOptionalNullMap(map: Map<String, Variant_NullType_String?>): Map<String, Variant_NullType_String?> {
    return map
  }

  override fun extractMap(mapWrapper: MapWrapper): Map<String, String> {
    return mapWrapper.map
  }

  override fun calculateFibonacciSync(value: Double): Long {
    val n = value.toInt()
    if (n == 0) return 0L
    if (n == 1) return 1L

    var a = 0L
    var b = 1L
    for (i in 2..n) {
      val next = a + b
      a = b
      b = next
    }
    return b
  }

  override fun calculateFibonacciAsync(value: Double): Promise<Long> {
    return Promise.parallel { calculateFibonacciSync(value) }
  }

  override fun wait(seconds: Double): Promise<Unit> {
    return Promise.async { delay(seconds.toLong() * 1000) }
  }

  override fun promiseThrows(): Promise<Unit> {
    return Promise.async {
      throw Error("Promise throws :)")
    }
  }

  override fun promiseReturnsInstantly(): Promise<Double> {
    return Promise.resolved(55.0)
  }

  override fun promiseReturnsInstantlyAsync(): Promise<Double> {
    return Promise.async {
      return@async 55.0
    }
  }

  override fun createPendingPromise(): Promise<Double> {
    check(pendingPromise == null) { "A pending Promise is already waiting for completion." }
    val promise = Promise<Double>()
    pendingPromise = promise
    return promise
  }

  override fun resolvePendingPromiseOnWorker() {
    val promise = checkNotNull(pendingPromise) { "No pending Promise is waiting for completion." }
    // Only JS calls access the slot; the worker owns the extracted Promise.
    pendingPromise = null
    promiseScope.launch {
      promise.resolve(55.0)
    }
  }

  override fun promiseThatResolvesVoidInstantly(): Promise<Unit> {
    return Promise.resolved()
  }

  override fun promiseThatResolvesToUndefined(): Promise<Double?> {
    return Promise.resolved(null)
  }

  override fun awaitNullablePromise(): Promise<Double?> {
    return Promise.async {
      Promise.resolved<Double?>(null).await()
    }
  }

  override fun awaitAndGetPromise(promise: Promise<Double>): Promise<Double> {
    return Promise.async {
      val result = promise.await()
      return@async result
    }
  }

  override fun awaitAndGetComplexPromise(promise: Promise<Car>): Promise<Car> {
    return Promise.async {
      val result = promise.await()
      return@async result
    }
  }

  override fun awaitPromise(promise: Promise<Unit>): Promise<Unit> {
    return Promise.async {
      promise.await()
    }
  }

  override fun callCallback(callback: Callback<() -> Unit>) {
    callback()
  }

  override fun callInlineCallback(callback: Callback<() -> Unit>) {
    callback.callSync()
  }

  override fun callInlineCallbackWithValue(
    value: Double,
    callback: Callback<(value: Double) -> Double>,
  ): Double {
    return callback.callSync(value)
  }

  override fun callCallbackThatReturnsPromiseVoid(callback: Callback<() -> Promise<Unit>>): Promise<Unit> {
    return Promise.async {
      callback().await().await()
    }
  }

  override fun createNativeCallback(wrappingJsCallback: Callback<(num: Double) -> Unit>): Callback<(num: Double) -> Unit> {
    return Callback.native { num ->
      wrappingJsCallback(num)
    }
  }

  override fun callWithOptional(
    value: Double?,
    callback: Callback<(maybe: Double?) -> Unit>,
  ) {
    callback(value)
  }

  override fun getValueFromJSCallbackAndWait(getValue: Callback<() -> Double>): Promise<Double> {
    return Promise.async {
      getValue().await()
    }
  }

  override fun getValueFromJsCallback(
    callback: Callback<() -> String>,
    andThenCall: Callback<(valueFromJs: String) -> Unit>,
  ): Promise<Unit> {
    return Promise.async {
      val jsResult = callback().await()
      andThenCall.callAndForget(jsResult)
    }
  }

  override fun callSyncCallback(
    value: Double,
    callback: Callback<(value: Double) -> Unit>,
  ) {
    callback.callSync(value)
  }

  override fun callAsyncCallback(
    value: Double,
    callback: Callback<(value: Double) -> Double>,
  ): Promise<Double> {
    return callback.callAsync(value)
  }

  override fun callAsyncVoidCallback(callback: Callback<() -> Unit>): Promise<Unit> {
    return callback.callAsync()
  }

  override fun callAsyncBooleanCallback(
    value: Boolean,
    callback: Callback<(value: Boolean) -> Boolean>,
  ): Promise<Boolean> {
    return callback.callAsync(value)
  }

  override fun awaitAsyncCallback(
    value: Double,
    callback: Callback<(value: Double) -> Double>,
  ): Promise<Double> {
    return Promise.async {
      val result = callback.callAsync(value).await()
      return@async result + 1
    }
  }

  override fun callAndForgetCallback(
    value: Double,
    callback: Callback<(value: Double) -> Double>,
  ) {
    callback.callAndForget(value)
  }

  override fun callNativeCallbackAsync(value: Double): Promise<Double> {
    val callback: Callback<(value: Double) -> Double> = Callback.native { input -> input * 2 }
    return callback.callAsync(value)
  }

  override fun callThrowingNativeCallbackAsync(message: String): Promise<Unit> {
    val callback: Callback<() -> Unit> = Callback.native { throw Error(message) }
    return callback.callAsync()
  }

  override fun callThrowingNativeCallbackAndForget(message: String) {
    val callback: Callback<() -> Unit> = Callback.native { throw Error(message) }
    callback.callAndForget()
  }

  override fun callInlineCallbackThenEscape(
    value: Double,
    callback: Callback<(value: Double) -> Double>,
  ): Promise<Double> {
    // Kotlin cannot borrow callbacks, so this one is already escaped.
    val first = callback.callSync(value)
    return callback.callAsync(first)
  }

  override fun getSharedNumberCallback(shared: HybridSharedSpecializationsSpec): Callback<(value: Double) -> Unit> {
    return shared.numberCallback
  }

  override fun callAll(
    first: Callback<() -> Unit>,
    second: Callback<() -> Unit>,
    third: Callback<() -> Unit>,
  ) {
    first()
    second()
    third()
  }

  override fun callSumUpNTimes(
    callback: Callback<() -> Double>,
    n: Double,
  ): Promise<Double> {
    return Promise.async {
      var result = 0.0
      repeat(n.toInt()) { result += callback().await() }
      result
    }
  }

  override fun callbackAsyncPromise(callback: Callback<() -> Promise<Double>>): Promise<Double> {
    return Promise.async {
      callback().await().await()
    }
  }

  override fun callbackAsyncPromiseBuffer(callback: Callback<() -> Promise<ArrayBuffer>>): Promise<ArrayBuffer> {
    val result = Promise<ArrayBuffer>()
    callback()
      .then { promise ->
        promise
          .then { buffer -> result.resolve(buffer) }
          .catch { error -> result.reject(error) }
      }.catch { error -> result.reject(error) }
    return result
  }

  override fun getComplexCallback(): Callback<(value: Double) -> Unit> {
    return Callback.native { value ->
      Log.i(TAG, "Callback called with $value.")
    }
  }

  override fun twoOptionalCallbacks(
    value: Double,
    first: Callback<(value: Double) -> Unit>?,
    second: Callback<(value: String) -> Unit>?,
  ) {
    first?.let { first ->
      first(value)
    }
    second?.let { second ->
      second("Hello!")
    }
  }

  override fun errorCallback(onError: Callback<(error: Throwable) -> Unit>) {
    val error = Error("Some Error!")
    onError(error)
  }

  override fun getCar(): Car {
    return Car(2018.0, "Lamborghini", "Huracán", 640.0, Powertrain.GAS, null, emptyArray(), true, null, doubleArrayOf(100.0, 10.0), null)
  }

  override fun isCarElectric(car: Car): Boolean {
    return car.powertrain == Powertrain.ELECTRIC
  }

  override fun areCarsEqual(
    a: Car,
    b: Car,
  ): Boolean {
    return a.year == b.year &&
      a.make == b.make &&
      a.model == b.model &&
      a.power == b.power &&
      a.powertrain == b.powertrain &&
      a.driver == b.driver &&
      a.passengers.contentEquals(b.passengers) &&
      a.isFast == b.isFast &&
      a.favouriteTrack == b.favouriteTrack &&
      a.performanceScores.contentEquals(b.performanceScores) &&
      a.someVariant == b.someVariant
  }

  override fun getDriver(car: Car): Person? {
    return car.driver
  }

  override fun bounceCar(car: Car): Car {
    return car
  }

  override fun jsStyleObjectAsParameters(params: JsStyleStruct) {
    params.onChanged(params.value)
  }

  override fun roundtripUnsignedScalar(value: UnsignedScalar): UnsignedScalar = value

  override fun roundtripUnsignedValues(value: UnsignedValues): UnsignedValues = value

  override fun bounceWrappedJsStyleStruct(value: WrappedJsStruct): WrappedJsStruct {
    return value
  }

  override fun bounceOptionalWrapper(wrapper: OptionalWrapper): OptionalWrapper {
    return wrapper
  }

  override fun bounceOptionalCallback(value: OptionalCallback): OptionalCallback {
    return value
  }

  override fun bounceOptionalEnumStruct(value: OptionalEnumWrapper?): OptionalEnumWrapper? {
    return value
  }

  override fun createArrayBufferFromNativeBuffer(copy: Boolean): ArrayBuffer {
    val hardwareBuffer =
      HardwareBuffer.create(
        1024,
        1024,
        HardwareBuffer.RGBA_8888,
        1,
        HardwareBuffer.USAGE_CPU_WRITE_OFTEN or HardwareBuffer.USAGE_CPU_READ_OFTEN,
      )
    if (copy) {
      return ArrayBuffer.copy(hardwareBuffer)
    } else {
      return ArrayBuffer.wrap(hardwareBuffer)
    }
  }

  private fun HardwareBufferFormat.toAndroidFormat(): Int =
    when (this) {
      HardwareBufferFormat.RGBA_8888 -> HardwareBuffer.RGBA_8888
      HardwareBufferFormat.RGB_565 -> HardwareBuffer.RGB_565
      HardwareBufferFormat.RGBA_FP16 -> HardwareBuffer.RGBA_FP16
      HardwareBufferFormat.BLOB -> HardwareBuffer.BLOB
    }

  override fun createHardwareBuffer(
    width: Double,
    height: Double,
    layers: Double,
    format: HardwareBufferFormat,
  ): ArrayBuffer {
    val hardwareBuffer =
      HardwareBuffer.create(
        width.toInt(),
        height.toInt(),
        format.toAndroidFormat(),
        layers.toInt(),
        HardwareBuffer.USAGE_CPU_WRITE_OFTEN or HardwareBuffer.USAGE_CPU_READ_OFTEN,
      )
    return ArrayBuffer.wrap(hardwareBuffer)
  }

  override fun createArrayBuffer(): ArrayBuffer {
    return ArrayBuffer.allocate(1024 * 1024 * 10) // 10 MB
  }

  override fun createArrayBufferAsync(): Promise<ArrayBuffer> {
    return Promise.async { createArrayBuffer() }
  }

  override fun passVariant(either: Variant_Boolean_DoubleArray_Array_String__Double_String): Variant_Double_String {
    return either.match(
      { bool -> Variant_Double_String.create("holds something else!") },
      { doubleArray -> Variant_Double_String.create("holds something else!") },
      { stringArray -> Variant_Double_String.create("holds something else!") },
      { double -> Variant_Double_String.create(double) },
      { string -> Variant_Double_String.create(string) },
    )
  }

  override fun passAllEmptyObjectVariant(variant: Variant_HybridBaseSpec_OptionalWrapper): Variant_HybridBaseSpec_OptionalWrapper {
    return variant
  }

  override fun bounceComplexVariant(variant: CoreTypesVariant): CoreTypesVariant {
    return variant
  }

  override fun getVariantEnum(variant: Variant_OldEnum_Boolean): Variant_OldEnum_Boolean {
    return variant
  }

  override fun bounceVariantUnionEnum(variant: Variant_Powertrain_Car): Variant_Powertrain_Car {
    return variant
  }

  override fun getVariantWeirdNumbersEnum(variant: Variant_WeirdNumbersEnum_Boolean): Variant_WeirdNumbersEnum_Boolean {
    return variant
  }

  override fun getVariantObjects(variant: Variant_Person_Car): Variant_Person_Car {
    return variant
  }

  override fun passNamedVariant(variant: NamedVariant): NamedVariant {
    return variant
  }

  override fun getVariantHybrid(variant: Variant_HybridTestObjectSwiftKotlinSpec_Person): Variant_HybridTestObjectSwiftKotlinSpec_Person {
    return variant
  }

  override fun getBufferLastItem(buffer: ArrayBuffer): Double {
    val byteBuffer = buffer.getBuffer(false)
    val lastItem = byteBuffer[buffer.size - 1]
    return lastItem.toUByte().toDouble()
  }

  override fun setAllValuesTo(
    buffer: ArrayBuffer,
    value: Double,
  ) {
    val byteBuffer = buffer.getBuffer(false)
    byteBuffer.rewind()
    val byte = value.toInt().toByte()
    while (byteBuffer.hasRemaining()) {
      byteBuffer.put(byte)
    }
  }

  override fun copyBuffer(buffer: ArrayBuffer): ArrayBuffer {
    return ArrayBuffer.copy(buffer)
  }

  override fun bounceArrayBuffer(buffer: ArrayBuffer): ArrayBuffer {
    return buffer
  }

  override fun createChild(): HybridChildSpec {
    return HybridChild()
  }

  override fun createBase(): HybridBaseSpec {
    return HybridBase()
  }

  override fun createBaseActualChild(): HybridBaseSpec {
    return HybridChild()
  }

  override fun createGrandchild(): HybridGrandchildSpec = HybridGrandchild()

  override fun createChildActualGrandchild(): HybridChildSpec = HybridGrandchild()

  override fun createBaseActualGrandchild(): HybridBaseSpec = HybridGrandchild()

  override fun bounceGrandchild(grandchild: HybridGrandchildSpec): HybridGrandchildSpec = grandchild

  override fun bounceChild(child: HybridChildSpec): HybridChildSpec {
    return child
  }

  override fun bounceBase(base: HybridBaseSpec): HybridBaseSpec {
    return base
  }

  override fun bounceChildBase(child: HybridChildSpec): HybridBaseSpec {
    return child
  }

  override fun castBase(base: HybridBaseSpec): HybridChildSpec {
    if (base !is HybridChildSpec) {
      throw Error("Cannot cast Base to Child!")
    }
    return base
  }

  override fun newTestObject(): HybridTestObjectSwiftKotlinSpec {
    return HybridTestObjectKotlin()
  }

  override fun newTestObjectAsync(): Promise<HybridTestObjectSwiftKotlinSpec> {
    return Promise.parallel<HybridTestObjectSwiftKotlinSpec> {
      HybridTestObjectKotlin()
    }
  }

  override fun callbackSync(callback: Callback<() -> Double>): Double {
    val value = callback.callSync()
    return value
  }

  override fun getSyncNumberCallback(): Callback<() -> Double> {
    return Callback.native { 55.0 }
  }

  override fun bounceSyncInt64Callback(callback: Callback<(value: Long) -> Long>): Callback<(value: Long) -> Long> {
    return callback
  }

  override fun bounceExternalHybrid(externalObject: HybridSomeExternalObjectSpec): HybridSomeExternalObjectSpec {
    return externalObject
  }

  override fun bounceExternalStruct(externalStruct: ExternalObjectStruct): ExternalObjectStruct {
    return externalStruct
  }

  override fun bounceCppOnlyValue(value: CppOnlyValue): CppOnlyValue = value

  override fun bounceExternalVariant(variant: StringOrExternal): StringOrExternal {
    return variant
  }

  override fun createExternalVariantFromFunc(factory: Callback<() -> HybridSomeExternalObjectSpec>): HybridSomeExternalObjectSpec {
    val obj = factory.callSync()
    return obj
  }

  override fun createInternalObject(): HybridSomeExternalObjectSpec {
    return HybridSomeInternalObject()
  }

  override fun dispose() {
    super.dispose()
    this.optionalCallback?.let { callback ->
      callback(13.0)
    }
  }

  private fun stringify(value: Double): String {
    return BigDecimal
      .valueOf(value)
      .stripTrailingZeros()
      .toPlainString()
  }
}
