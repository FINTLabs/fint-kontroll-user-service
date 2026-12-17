package no.novari.fintkontrolluserservice.user

import io.mockk.every
import io.mockk.mockk
import no.novari.cache.FintCache
import no.novari.fint.model.resource.Link
import no.novari.fint.model.resource.administrasjon.organisasjon.OrganisasjonselementResource
import no.novari.fint.model.resource.administrasjon.personal.ArbeidsforholdResource
import no.novari.fint.model.resource.administrasjon.personal.PersonalressursResource
import no.novari.fint.model.resource.felles.PersonResource
import no.novari.fint.model.resource.utdanning.elev.SkoleressursResource
import no.novari.fintkontrolluserservice.entra.EntraAttributes
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.Date
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EmployeeUserFactoryTest {
    private val personalressursCache = mockk<FintCache<String, PersonalressursResource>>()
    private val personCache = mockk<FintCache<String, PersonResource>>()
    private val arbeidsforholdCache = mockk<FintCache<String, ArbeidsforholdResource>>()
    private val organisasjonselementCache = mockk<FintCache<String, OrganisasjonselementResource>>()
    private val ansattSkoleressursCache = mockk<FintCache<String, SkoleressursResource>>()
    private val entraUserService = mockk<EntraUserService>()
    private val gyldighetsPeriodeService = mockk<GyldighetsPeriodeService>()

    private val factory =
        EmployeeUserFactory(
            personalressursCache,
            personCache,
            arbeidsforholdCache,
            organisasjonselementCache,
            ansattSkoleressursCache,
            entraUserService,
            gyldighetsPeriodeService,
            0,
        )

    @Test
    fun `all skips employees without arbeidsforhold`() {
        every { personalressursCache.allDistinct } returns listOf(employee())

        assertTrue(factory.all(Date()).isEmpty())
    }

    @Test
    fun `create marks employee invalid when no linked employment is found`() {
        val employee =
            employee().apply {
                addPerson(Link("https://example.test/person/person-1"))
                addArbeidsforhold(Link("https://example.test/arbeidsforhold/employment-1"))
            }
        every { personCache.getOptional("person-1") } returns Optional.of(PersonResource())
        every { arbeidsforholdCache.getOptional("employment-1") } returns Optional.empty()
        every { ansattSkoleressursCache.allDistinct } returns emptyList()
        every { entraUserService.getEntraAttributes("employee-1") } returns
            EntraAttributes(
                email = "employee@example.test",
                userName = "employee",
                objectId = null,
                status = UserStatus.ACTIVE,
            )

        val candidate = factory.create(employee, Date())

        assertEquals(UserStatus.INVALID, candidate?.fintStatus)
    }

    @Test
    fun `create excludes an expired workplace from the employee organisation units`() {
        val now = Date.from(Instant.parse("2026-12-17T12:00:00Z"))
        val activePeriod = period(start = "2026-01-01T00:00:00Z")
        val expiredPeriod = period(start = "2025-01-01T00:00:00Z", end = "2026-01-01T00:00:00Z")
        val employee =
            employee().apply {
                addPerson(Link("https://example.test/person/person-1"))
                addArbeidsforhold(Link("https://example.test/arbeidsforhold/employment-1"))
                ansettelsesperiode = activePeriod
            }
        val employment =
            ArbeidsforholdResource().apply {
                hovedstilling = true
                gyldighetsperiode = activePeriod
                addArbeidssted(Link("https://example.test/organisasjon/workplace-1"))
            }
        val expiredWorkplace =
            OrganisasjonselementResource().apply {
                navn = "Expired workplace"
                gyldighetsperiode = expiredPeriod
            }

        every { personCache.getOptional("person-1") } returns Optional.of(PersonResource())
        every { arbeidsforholdCache.getOptional("employment-1") } returns Optional.of(employment)
        every { organisasjonselementCache.getOptional("workplace-1") } returns Optional.of(expiredWorkplace)
        every { ansattSkoleressursCache.allDistinct } returns emptyList()
        every { entraUserService.getEntraAttributes("employee-1") } returns activeEntraUser()
        every { gyldighetsPeriodeService.isValid(activePeriod, now, 0) } returns true
        every { gyldighetsPeriodeService.isValid(expiredPeriod, now, 0) } returns false

        val candidate = factory.create(employee, now)

        assertEquals(UserStatus.ACTIVE, candidate?.fintStatus)
        assertNull(candidate?.mainOrganisationUnitName)
        assertTrue(candidate?.organisationUnitIds?.isEmpty() == true)
    }

    private fun period(
        start: String,
        end: String? = null,
    ) =
        no.novari.fint.model.felles.kompleksedatatyper.Periode().apply {
            this.start = Date.from(Instant.parse(start))
            this.slutt = end?.let { Date.from(Instant.parse(it)) }
        }

    private fun activeEntraUser() =
        EntraAttributes(
            email = "employee@example.test",
            userName = "employee",
            objectId = null,
            status = UserStatus.ACTIVE,
        )

    private fun employee() =
        PersonalressursResource().apply {
            addSelf(Link("https://example.test/personalressurs/employee-1"))
        }
}
