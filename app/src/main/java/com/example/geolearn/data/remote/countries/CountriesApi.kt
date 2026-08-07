package com.example.geolearn.data.remote.countries

import com.example.geolearn.data.remote.countries.dto.CountriesEnvelopeDto
import retrofit2.http.GET
import retrofit2.http.Query

/** RESTCountries. Base URL `https://api.restcountries.com/`. */
interface CountriesApi {

    @GET("countries/v5")
    suspend fun listCountries(
        @Query("limit") limit: Int = MAX_PAGE_SIZE,
        @Query("offset") offset: Int = 0,
        @Query("response_fields") responseFields: String = DEFAULT_FIELDS,
    ): CountriesEnvelopeDto

    companion object {
        const val BASE_URL = "https://api.restcountries.com/"

        /** The free tier rejects anything above this */
        const val MAX_PAGE_SIZE = 100

        /** Without this allowlist each country carries 26 name translations */
        const val DEFAULT_FIELDS: String =
            "names.common,names.official,names.alternates," +
                "codes.alpha_2,codes.alpha_3," +
                "capitals,flag.url_png,flag.emoji," +
                "region,subregion,continents," +
                "area.kilometers,population,landlocked,borders,coordinates," +
                "currencies,languages,timezones,classification"
    }
}
