package ir.iraniyaragh.core.model

import androidx.paging.PagingSource
import androidx.paging.PagingState
import ir.iraniyaragh.core.common.AppErrorException
import ir.iraniyaragh.core.common.AppResult

class ProductPagingSource(
    private val repository: CatalogRepository,
    private val query: ProductQuery,
) : PagingSource<Int, ProductSummary>() {
    override fun getRefreshKey(state: PagingState<Int, ProductSummary>): Int? = state.anchorPosition?.let { position ->
        state.closestPageToPosition(position)?.let { page ->
            page.prevKey?.plus(1) ?: page.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProductSummary> {
        val page = params.key ?: 1
        return when (val result = repository.products(
            query.copy(page = page, perPage = params.loadSize.coerceIn(1, MAX_PRODUCT_PAGE_SIZE)),
        )) {
            is AppResult.Success -> {
                val meta = result.data.meta
                LoadResult.Page(
                    data = result.data.items,
                    prevKey = if (page > 1) page - 1 else null,
                    nextKey = if (page < meta.pages) page + 1 else null,
                )
            }
            is AppResult.Failure -> LoadResult.Error(AppErrorException(result.error))
        }
    }

    private companion object {
        const val MAX_PRODUCT_PAGE_SIZE = 100
    }
}

class SearchPagingSource(
    private val repository: CatalogRepository,
    private val query: SearchQuery,
) : PagingSource<Int, ProductSummary>() {
    override fun getRefreshKey(state: PagingState<Int, ProductSummary>): Int? = state.anchorPosition?.let { position ->
        state.closestPageToPosition(position)?.let { page ->
            page.prevKey?.plus(1) ?: page.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProductSummary> {
        val page = params.key ?: 1
        if (query.q.length !in 2..150) {
            return LoadResult.Page(data = emptyList(), prevKey = null, nextKey = null)
        }
        return when (val result = repository.search(
            query.copy(page = page, perPage = params.loadSize.coerceIn(1, MAX_SEARCH_PAGE_SIZE)),
        )) {
            is AppResult.Success -> {
                val meta = result.data.page.meta
                LoadResult.Page(
                    data = result.data.page.items,
                    prevKey = if (page > 1) page - 1 else null,
                    nextKey = if (page < meta.pages) page + 1 else null,
                )
            }
            is AppResult.Failure -> LoadResult.Error(AppErrorException(result.error))
        }
    }

    private companion object {
        const val MAX_SEARCH_PAGE_SIZE = 24
    }
}
