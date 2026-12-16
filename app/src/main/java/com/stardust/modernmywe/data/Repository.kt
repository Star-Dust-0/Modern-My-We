package com.stardust.modernmywe.data

interface LineRepository {
    suspend fun signIn(number: String, password: String): Result<Unit>
    suspend fun load(): Result<LineData>
}

/** Sample numbers used for design review and debug builds. */
object DemoRepository : LineRepository {
    override suspend fun signIn(number: String, password: String) = Result.success(Unit)

    override suspend fun load(): Result<LineData> = Result.success(
        LineData(
            number = "0101 234 5678",
            operator = "WE",
            plan = "Indigo Max 40",
            lineCount = 2,
            cycle = Cycle(day = 21, length = 30, startLabel = "26 Nov", endLabel = "25 Dec"),
            data = Allowance(used = 27.4, total = 40.0, unit = "GB"),
            avgGbPerDay = 1.3,
            last15Days = listOf(75.0, 50.0, 88.0, 38.0, 131.0, 119.0, 25.0, 75.0, 100.0, 56.0, 150.0, 69.0, 44.0, 81.0, 56.0),
            minutes = Allowance(used = 1186.0, total = 2500.0, unit = "min"),
            messages = Allowance(used = 143.0, total = 500.0, unit = "SMS"),
            intlMinutes = Allowance(used = 38.0, total = 100.0, unit = "min"),
            bill = Bill(amountEgp = 415.0, due = "25 Dec", autopay = false),
            addOn = AddOn(name = "Nitro 5 GB add-on", leftGb = 3.2, expires = "20 Dec"),
            topApps = listOf(AppUse("YouTube", 9.8), AppUse("Instagram", 4.2), AppUse("Chrome", 2.1)),
        )
    )
}

/**
 * Real my.te.eg connection. Sign-in goes through [PortalApi] and the session is kept in [SessionStore].
 * Loading usage data waits for the verified portal contract.
 */
class WeRepository(private val api: PortalApi, private val store: SessionStore) : LineRepository {
    override suspend fun signIn(number: String, password: String): Result<Unit> = try {
        store.save(api.signIn(number, password))
        Result.success(Unit)
    } catch (e: AuthException) {
        Result.failure(e)
    } catch (e: java.io.IOException) {
        Result.failure(AuthException(AuthFailure.Network))
    } catch (e: Exception) {
        Result.failure(AuthException(AuthFailure.Unknown(e.message)))
    }

    override suspend fun load(): Result<LineData> =
        Result.failure(IllegalStateException("Loading line data from my.te.eg is not built yet."))
}
