package ir.iraniyaragh.core.testing

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AddressDraft
import ir.iraniyaragh.core.model.CustomerAccount
import ir.iraniyaragh.core.model.CustomerProfileRepository

class FakeCustomerProfileRepository : CustomerProfileRepository {
    var getResult: AppResult<CustomerAccount> = AppResult.Success(
        CustomerAccount("fixture-id", "+989123456789", null, null, 1, emptyList()),
    )
    var initializeResult: AppResult<CustomerAccount> = getResult
    var updateResult: AppResult<CustomerAccount> = getResult
    var addressResult: AppResult<CustomerAccount> = getResult
    var lastExpectedVersion: Int? = null
    var lastUpdateNames: Pair<String?, String?>? = null
    var lastAddresses: List<AddressDraft> = emptyList()

    override suspend fun get(): AppResult<CustomerAccount> = getResult

    override suspend fun initialize(): AppResult<CustomerAccount> = initializeResult

    override suspend fun update(
        expectedVersion: Int,
        firstName: String?,
        lastName: String?,
        idempotencyKey: String,
    ): AppResult<CustomerAccount> {
        lastExpectedVersion = expectedVersion
        lastUpdateNames = firstName to lastName
        return updateResult
    }

    override suspend fun replaceAddresses(
        expectedVersion: Int,
        addresses: List<AddressDraft>,
        idempotencyKey: String,
    ): AppResult<CustomerAccount> {
        lastExpectedVersion = expectedVersion
        lastAddresses = addresses
        return addressResult
    }
}
