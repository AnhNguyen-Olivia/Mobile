# Lab: City Search and a Forecast Chart

## Abbreviations used in this document

| Abbreviation | Full term |
|---|---|
| UI | User Interface |
| API | Application Programming Interface |
| HTTP | HyperText Transfer Protocol |
| JSON | JavaScript Object Notation |
| IO | Input/Output |

**Starting project:** `JetPackWeatherForecastStarter.zip` — an exact copy of last week's finished `JetPackWeatherBenCat` lab (the working "Ben Cat" button and its `fetchBenCatTemperature()` call), renamed throughout. **Today's work replaces the single hardcoded city with a real search**, and adds a multi-day temperature chart for whichever city you select — both built on the exact same coroutine/`HttpURLConnection`/kotlinx-serialization pattern from last week.

**You will need:** a running emulator or physical device (API level 23 or higher) with a working internet connection, and about two hours.

By the end of this lab, you'll be able to type any city name, pick the right one from a list of real matches (including telling apart two different places that happen to share a name), and see that city's real 7-day high/low temperature forecast drawn as a line chart — built entirely from Compose's `Canvas`, no charting library.

---

## Table of contents

- [Learning objectives](#learning-objectives)
- [0. Unpack the starter and confirm it builds](#0-unpack-the-starter-and-confirm-it-builds)
- [1. Look at the geocoding API before writing any code](#1-look-at-the-geocoding-api-before-writing-any-code)
- [2. Model the search response](#2-model-the-search-response)
- [3. Write the search call](#3-write-the-search-call)
- [4. Build the search UI](#4-build-the-search-ui)
- [5. Checkpoint: search works](#5-checkpoint-search-works)
- [6. Fetch a multi-day forecast](#6-fetch-a-multi-day-forecast)
- [7. Draw the chart with Canvas](#7-draw-the-chart-with-canvas)
- [8. Checkpoint: the whole flow works](#8-checkpoint-the-whole-flow-works)
- [9. Write a test for it](#9-write-a-test-for-it)
- [Wrap-up](#wrap-up)
- [Self-check](#self-check)
- [Exercise](#exercise)

---

## Learning objectives

By the end of this lab, you should be able to:

1. Call a second REST endpoint from the same API family, reusing the connection/timeout/parsing pattern from a previous call instead of rewriting it.
2. Model a JSON field that is sometimes entirely absent from the response (not `null` — *missing*), and handle it without crashing.
3. Design one combined state type for two chained asynchronous steps (search, then a dependent fetch), instead of two separate, looser pieces of state.
4. Draw a simple line chart directly with Compose's `Canvas`, including correctly mapping a data value range onto pixel coordinates.
5. Extend an existing instrumented test pattern to cover a new, chained asynchronous flow.

---

## 0. Unpack the starter and confirm it builds

Unzip `JetPackWeatherForecastStarter.zip`. Open it in Android Studio and let Gradle sync. Then:

```bash
./gradlew assembleDebug
```

✅ **Checkpoint:** this succeeds with no changes from you. Install and run it — you'll see exactly last week's "Ben Cat" button, still working. Nothing about the Gradle setup needs to change today; everything you need is already a dependency.

---

## 1. Look at the geocoding API before writing any code

Open-Meteo has a companion **geocoding** API — same no-API-key, no-account family as the forecast endpoint you already used last week, but a different base URL:

```bash
curl "https://geocoding-api.open-meteo.com/v1/search?name=Hanoi&count=10&language=en&format=json"
```

You should get back something like this (the exact `id`s, `timezone`s, and a couple of extra Vietnamese matches may vary, but the shape and the three "Hanoi" entries won't):

```json
{
  "results": [
    { "id": 1581130, "name": "Hanoi", "latitude": 21.0245, "longitude": 105.84117, "elevation": 10.0, "feature_code": "PPLC", "country_code": "VN", "admin1_id": 1581129, "timezone": "Asia/Bangkok", "population": 8053663, "country_id": 1562822, "country": "Vietnam", "admin1": "Hanoi" },
    { "id": 8554466, "name": "Hanoi", "latitude": 20.32773, "longitude": 106.01208, "elevation": 5.0, "feature_code": "PPLA2", "country_code": "VN", "admin1_id": 1581129, "admin2_id": 1905122, "admin3_id": 8616107, "timezone": "Asia/Ho_Chi_Minh", "country_id": 1562822, "country": "Vietnam", "admin1": "Hanoi", "admin2": "Cầu Giấy District", "admin3": "Phường Dịch Vọng Hậu" },
    { "id": 2096361, "name": "Hanoi", "latitude": -5.67082, "longitude": 142.4823, "elevation": 2781.0, "feature_code": "PPL", "country_code": "PG", "admin1_id": 2086331, "timezone": "Pacific/Port_Moresby", "country_id": 2088628, "country": "Papua New Guinea", "admin1": "Southern Highlands Province" }
  ],
  "generationtime_ms": 0.137
}
```

**Notice there are three different real places named "Hanoi"** — two in Vietnam, and one in Papua New Guinea — buried inside a response with a lot of other fields (`id`, `elevation`, `feature_code`, `timezone`, `population`, and more) you have no use for. This is exactly why your search UI (section 4) needs to show a *list* of matches with enough detail to tell them apart, not just jump straight to the first result. **Look closely at the two Vietnamese entries before moving on: their `admin1` is identical ("Hanoi") and their `country` is identical ("Vietnam") — only `admin2` differs** ("Cầu Giấy District" on the second one, absent on the first). Keep that in mind for section 4 — it's the reason `CityResultRow` below needs `admin2`, not just `admin1`/`country`, to actually tell these two apart on screen.

**Now run a search you expect to find nothing for:**

```bash
curl "https://geocoding-api.open-meteo.com/v1/search?name=zzzznonexistentcityxyz&count=5&language=en&format=json"
```

```json
{ "generationtime_ms": 0.128 }
```

**Look closely — there is no `results` key at all in this response.** Not `"results": null`, not `"results": []` — the key is simply missing. Keep this in mind for section 2; it's a real failure mode you'll hit the first time you (or a classmate) fat-fingers a search, not a hypothetical.

---

## 2. Model the search response

In `WeatherApi.kt`, add:

```kotlin
import kotlinx.serialization.SerialName

@Serializable
data class CityResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String = "",
    val admin1: String = "",
    val admin2: String = ""
)

@Serializable
data class GeocodingResponse(val results: List<CityResult>? = null)
```

**Stop and think about `results: List<CityResult>?`, with the `?` and the `= null` default — this is the one new idea in this section, and skipping it causes a real crash.** If you declared this as a plain, non-nullable `List<CityResult>`, what would happen when you called this against the "no matches" response from section 1? kotlinx-serialization would throw a `MissingFieldException` — immediately, on every zero-result search, which (unlike last week's `ignoreUnknownKeys` situation, where an extra field was silently fine to skip) is a **required** field that's genuinely sometimes just not there. The `?` makes "field present but `null`" and "field absent entirely" both decode to the same Kotlin `null`; the `= null` default means even an entirely missing key still decodes successfully instead of throwing.

`admin1`, `admin2`, and `country` default to `""` because you'll want to display them (section 4), but a result could in principle be missing any one of them — defaulting avoids a second nullability headache for fields you're only ever going to read, never require. **`admin2` specifically earns its place here, not as an afterthought:** section 1 already pointed out that the two real Vietnamese "Hanoi" results share the same `admin1` and `country` — if `CityResult` stopped at those two fields, your search UI would show two rows reading identically, with no way for a user to tell which one they're tapping. `admin2` is what actually breaks that tie (see section 4.3).

---

## 3. Write the search call

```kotlin
import java.net.URLEncoder

private const val GEOCODING_BASE_URL = "https://geocoding-api.open-meteo.com/v1/search"

suspend fun searchCities(query: String): List<CityResult> {
    val encodedQuery = URLEncoder.encode(query, "UTF-8")
    val url = "$GEOCODING_BASE_URL?name=$encodedQuery&count=10&language=en&format=json"
    val body = httpGet(url)
    return json.decodeFromString<GeocodingResponse>(body).results ?: emptyList()
}
```

**Two details worth not skipping:**

- **`URLEncoder.encode(query, "UTF-8")`, not pasting `query` straight into the URL string.** A search for `"Ho Chi Minh"` has a space in it; a search for `"Bến Cát"` has accented characters. Neither is valid, as-is, inside a URL's query string — try removing the `URLEncoder.encode(...)` call and searching for a multi-word city to see the request fail.
- **`.results ?: emptyList()`** — this is where section 2's nullable `results` field gets resolved into something the rest of your code never has to think about again: `searchCities` always returns a plain `List<CityResult>`, empty or not, with the "was the key even there?" question already answered right here.

**You may notice `httpGet(url)` isn't something you wrote.** It's a small helper already in the starter's `WeatherApi.kt` — it's exactly last week's `fetchBenCatTemperature()` body (open a connection, set timeouts, check the response code, read the body, disconnect in a `finally`), pulled out once so you don't have to retype that same boilerplate for every new endpoint. Nothing about the underlying mechanism is different from what you already built last week; it's the same code, now shared by three calls instead of copy-pasted into each one.

---

## 4. Build the search UI

### 4.1 One combined state for the whole screen

In `MainActivity.kt`:

```kotlin
sealed interface ForecastUiState {
    data object Idle : ForecastUiState
    data object Searching : ForecastUiState
    data class SearchResults(val results: List<CityResult>) : ForecastUiState
    data object SearchFailed : ForecastUiState
    data class LoadingForecast(val city: CityResult) : ForecastUiState
    data class ForecastLoaded(val city: CityResult, val daily: DailyForecast) : ForecastUiState
    data class ForecastFailed(val city: CityResult, val message: String) : ForecastUiState
}
```

**Why one sealed interface covering both "search" and "forecast," instead of two separate ones?** Think about it before reading on: is there ever a moment where it makes sense to show search results *and* a forecast chart on screen at the same time? Is there ever a moment where selecting a city shouldn't immediately start a forecast fetch? If the answer to both is no, then the two concerns were never really independent — they're one continuous sequence (search → pick a result → fetch its forecast), and one state models that sequence directly, making "show both at once" or "a city is selected but nothing is loading and no forecast exists" impossible to represent at all, the same way last week's `WeatherUiState` made "loading *and* already have a result" impossible.

### 4.2 Wire it up, following the same shape as last week's `onBenCatClick`

```kotlin
@Composable
fun WeatherForecastApp() {
    val scope = rememberCoroutineScope()
    var uiState by remember { mutableStateOf<ForecastUiState>(ForecastUiState.Idle) }

    ForecastScreen(
        uiState = uiState,
        onSearch = { query ->
            uiState = ForecastUiState.Searching
            scope.launch {
                uiState = try {
                    val results = searchCities(query)
                    if (results.isEmpty()) ForecastUiState.SearchFailed
                    else ForecastUiState.SearchResults(results)
                } catch (e: Exception) {
                    ForecastUiState.SearchFailed
                }
            }
        },
        onCitySelected = { city ->
            uiState = ForecastUiState.LoadingForecast(city)
            scope.launch {
                uiState = try {
                    ForecastUiState.ForecastLoaded(city, fetchDailyForecast(city.latitude, city.longitude))
                } catch (e: Exception) {
                    ForecastUiState.ForecastFailed(city, e.message ?: "Unknown error")
                }
            }
        }
    )
}
```

Notice this is exactly last week's `onBenCatClick` shape, twice: set a loading-flavored state synchronously, `scope.launch` the real call, land on a result state inside `try`/`catch`. Nothing new to learn here — the point of this section is recognizing it's the *same* pattern applied twice in sequence, not two new patterns.

### 4.3 The screen itself

Replace the single "Ben Cat" button with a text field + search button, and render each `ForecastUiState` case. A reasonable shape for the results list — each row showing the city name plus enough detail to disambiguate it:

```kotlin
@Composable
private fun CityResultRow(city: CityResult, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp)) {
        Text(text = city.name, fontSize = 18.sp)
        Text(text = listOf(city.admin2, city.admin1, city.country).filter { it.isNotBlank() }.joinToString(", "))
    }
}
```

**`admin2` goes first in that list, not last — try it both ways and see why.** Run a search for "Hanoi" with `admin2` left out of the `listOf(...)` entirely: two of the three rows read "Hanoi, Vietnam" / "Hanoi, Vietnam," indistinguishable, because those two results share the same `admin1` and `country`. Put `admin2` back in, first, and the same two rows read "Hanoi, Vietnam" / "Cầu Giấy District, Hanoi, Vietnam" — genuinely different. **Worth being honest with yourself about *why* this works, not just that it does:** it's not that `admin2` is guaranteed to differ between any two same-named results — it's a coincidence of this specific pair that one result happens to have no `admin2` at all while the other does. Nothing about the API promises two genuinely different places can never share `admin1`, `country`, *and* `admin2` too. A fully bulletproof fix would use the response's own `id` field, which this app deliberately doesn't model, in keeping with "model only the fields you use" — worth thinking about as an exercise: what would you add to guarantee two rows are never visually identical, and is it worth the extra field?

Build the rest of `ForecastScreen` yourself: an `OutlinedTextField` + `Button("Search")` at the top (disable the button when the field is blank, the same way `AddPersonForm` did back in the Room classes), then a `when (uiState)` with one branch per case — `SearchResults` renders a `LazyColumn` of `CityResultRow`s calling `onCitySelected`, `LoadingForecast`/`ForecastLoaded`/`ForecastFailed` each show the selected city's name (`ForecastChart` for the loaded case — see section 7).

---

## 5. Checkpoint: search works

```bash
./gradlew installDebug
```

Type "Hanoi" and tap Search. You should see a list of several real, different matches — notice the two different Vietnamese entries and the one in Papua New Guinea, distinguishable only by the subtitle text. Try a nonsense city name and confirm you see a clear "no results" message instead of a blank screen or a crash.

---

## 6. Fetch a multi-day forecast

```kotlin
private const val DAILY_FORECAST_DAYS = 7

@Serializable
data class DailyForecast(
    val time: List<String>,
    @SerialName("temperature_2m_max") val temperatureMax: List<Double>,
    @SerialName("temperature_2m_min") val temperatureMin: List<Double>
)

@Serializable
data class DailyForecastResponse(val daily: DailyForecast)

suspend fun fetchDailyForecast(latitude: Double, longitude: Double): DailyForecast {
    val url = "https://api.open-meteo.com/v1/forecast" +
        "?latitude=$latitude&longitude=$longitude" +
        "&daily=temperature_2m_max,temperature_2m_min" +
        "&timezone=auto&forecast_days=$DAILY_FORECAST_DAYS"
    val body = httpGet(url)
    return json.decodeFromString<DailyForecastResponse>(body).daily
}
```

**`@SerialName("temperature_2m_max")` is new — you haven't needed it before.** Last week, you matched a snake_case JSON key by spelling the Kotlin property the same way (`current_weather`). Here, `temperature_2m_max` would be an awkward, inconsistent Kotlin property name to actually use elsewhere in your code (`daily.temperature_2m_max` reads worse than `daily.temperatureMax`). `@SerialName("...")` lets you keep the idiomatic `camelCase` Kotlin name while still telling kotlinx-serialization exactly which JSON key to match it against. Either approach (spell it exactly like last week, or rename + annotate like this) is correct — this is simply the more readable choice once the property is going to be used in several places.

Run `curl` against this endpoint yourself (fill in real coordinates) before wiring it into the UI, the same habit as every other API call this course has used.

---

## 7. Draw the chart with Canvas

No charting library — build it from Compose's `Canvas` directly, the same "do it with primitives once" spirit as using `HttpURLConnection` instead of Retrofit last week.

```kotlin
@Composable
fun ForecastChart(temperatureMax: List<Double>, temperatureMin: List<Double>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(200.dp)) {
        val allValues = temperatureMax + temperatureMin
        val dataMin = allValues.min()
        val dataMax = allValues.max()
        val range = (dataMax - dataMin).let { if (it == 0.0) 1.0 else it }

        fun yFor(temperature: Double): Float {
            val fraction = (temperature - dataMin) / range
            return (size.height * (1f - fraction)).toFloat()
        }

        fun xFor(index: Int, count: Int): Float =
            if (count == 1) size.width / 2f else size.width * (index.toFloat() / (count - 1))

        // ... draw lines/points for temperatureMax and temperatureMin using
        // xFor/yFor and drawLine/drawCircle ...
    }
}
```

**Stop on `yFor` before writing the drawing code — this is the one idea in this section everyone gets backwards at least once.** Canvas's coordinate system has `y = 0` at the **top** and `y = size.height` at the **bottom** — the opposite of how a temperature axis normally reads (higher values higher up). If you map `fraction` straight to `size.height * fraction` with no `1f -`, the **hottest** day ends up drawn at the **bottom** of the chart and the **coldest** at the top — upside down. `1f - fraction` is the entire fix. Before writing the rest of the chart, try it both ways on a real forecast and actually look at which one reads correctly as "hot days are higher on the chart."

**The rest of `yFor`/`xFor` is linear interpolation, worth naming as a general, reusable idea, not something specific to charts:** rescale a real value into a `0`–`1` fraction of its own range, then rescale that fraction into a `0`–`size.height` (or `size.width`) pixel range. Any time you need to map "some real-world range of values" onto "some fixed range of pixels," this two-step pattern is the standard approach.

**`val range = (dataMax - dataMin).let { if (it == 0.0) 1.0 else it }` guards against a real edge case:** if every value in the week happens to be identical, `dataMax - dataMin` is `0.0`, and `yFor` would divide by zero. In Kotlin, floating-point division by zero doesn't throw — it silently produces `Infinity`/`NaN`, which draws nothing sensible and gives you no error to chase. Padding the range to a minimum of `1.0` means a flat week still draws a flat line in the middle of the chart.

Finish the composable yourself: draw each line as a sequence of `drawLine` calls connecting consecutive points (`for (i in 0 until points.size - 1)`), and mark each data point with `drawCircle`. Use two different, clearly distinguishable colors for the max and min lines, and label which is which somewhere on screen (a caption below the chart is enough).

---

## 8. Checkpoint: the whole flow works

Search for a real city, select one of the results, and confirm you see a correctly-oriented chart (hot days visibly higher than cold days) with both lines clearly distinguishable. Search for a city with an unusual or accented name (try "Bến Cát" itself, or another city with a space and/or accent in its name) and confirm the search still works — this is section 3's `URLEncoder.encode(...)` being exercised for real.

---

## 9. Write a test for it

Following the exact `waitUntilDisplayed` pattern from last week's `BenCatWeatherScreenTest.kt`:

```kotlin
@Test
fun searchingForBenCat_selectingIt_showsItsChart() {
    composeTestRule.onNodeWithText("City").performTextInput("Ben Cat")
    composeTestRule.onNodeWithText("Search").performClick()
    composeTestRule.waitUntilDisplayed("Ben Cat")

    composeTestRule.onNodeWithText("Ben Cat", substring = true).performClick()
    composeTestRule.waitUntilDisplayed("daily high")
}
```

**Nothing new here to re-derive — recognize it instead.** `onSearch` and `onCitySelected` both go through `scope.launch { ... }` calling a `suspend fun` that runs on `Dispatchers.IO`, for the exact same structural reason as last week's `fetchBenCatTemperature()`. The same race (asserting before a real network round trip has actually finished) exists here, twice over — once for the search, once for the forecast — and the same `waitUntilDisplayed` fix closes it both times.

Write a second test exercising section 1's zero-results edge case: search for a nonsense city name, and assert the "no results" message actually appears.

---

## Wrap-up

Nothing in today's lab was conceptually new — every piece (a second REST call reusing last week's connection/timeout/parsing shape, a sealed state modeling an async lifecycle, a bounded-`waitUntil` test for a real network race) is last week's pattern applied again, now twice in sequence instead of once. What was genuinely new: handling a field that's sometimes entirely *absent* from a JSON response (not `null` — missing), designing one combined state for two chained async steps instead of two loose ones, and the Canvas y-axis-direction gotcha every from-scratch chart runs into once. The real lesson underneath all of it: once you've built one clean networked-screen pattern, extending it to a second, related call is mostly a matter of recognizing where the same shape applies — not reinventing it.

---

## Self-check

1. What specifically would happen, and why, if `GeocodingResponse.results` were declared as a non-nullable `List<CityResult>` instead of `List<CityResult>?`?
2. Why does `searchCities` call `URLEncoder.encode(query, "UTF-8")` before building the URL? What real search would fail without it?
3. Why does this lab use one combined `ForecastUiState` instead of two separate states, one for search and one for the forecast?
4. In `ForecastChart`'s `yFor` function, what would visibly go wrong on screen if `1f -` were removed? Why does Canvas need it at all?
5. What does `val range = (dataMax - dataMin).let { if (it == 0.0) 1.0 else it }` protect against, concretely?
6. `DailyForecast.temperatureMax` is annotated `@SerialName("temperature_2m_max")`. Why is that annotation here, when last week's `current_weather` property needed no such annotation?

---

## Exercise

Add a third line to the chart: hover/select a specific day (tap a point) and show its exact high/low/date as text below the chart — or, if you'd rather extend the data instead of the interaction, add a third metric from the same `daily=` parameter (Open-Meteo's daily endpoint also supports `precipitation_probability_max`, among others — look at its documentation or just try adding the parameter and inspecting the response the same way you did in section 1) as a third line or a separate small indicator per day. Either direction is a reasonable extension of what you just built; pick whichever interests you more.
