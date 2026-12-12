// SPDX-License-Identifier: AGPL-3.0-or-later
// Test code: long scenarios and fixtures read better whole.
@file:Suppress("LongMethod", "NestedBlockDepth", "MaxLineLength", "MagicNumber")

package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.core.campaign.application.Change
import io.github.ertyio.suiterol.core.campaign.domain.CampaignId
import io.github.ertyio.suiterol.core.entitygraph.EntityRef
import io.github.ertyio.suiterol.core.entitygraph.EntityType
import io.github.ertyio.suiterol.features.characterclasses.application.CharacterClassChanges
import io.github.ertyio.suiterol.features.concepts.application.NewWorldConcept
import io.github.ertyio.suiterol.features.information.application.InfoItemChanges
import io.github.ertyio.suiterol.features.information.application.NewInfoItem
import io.github.ertyio.suiterol.features.items.application.NewItem
import io.github.ertyio.suiterol.features.links.application.NewFreeRelation
import io.github.ertyio.suiterol.features.links.domain.AttitudeValue
import io.github.ertyio.suiterol.features.links.domain.MentionTokens
import io.github.ertyio.suiterol.features.links.domain.RelationValidity
import io.github.ertyio.suiterol.features.locations.application.NewLocation
import io.github.ertyio.suiterol.features.npcs.application.NewNpc
import io.github.ertyio.suiterol.features.npcs.application.NpcChanges
import io.github.ertyio.suiterol.features.organizations.application.NewOrganization
import io.github.ertyio.suiterol.features.playercharacters.application.NewPc
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.statement.HttpResponse
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.uuid.Uuid

/** The entities of the campaign [PortabilityFixtures.seed] builds, by name. */
@Suppress("LongParameterList")
internal class SeededWorld(
    val campaign: CampaignId,
    val elira: Uuid,
    val varo: Uuid,
    val kael: Uuid,
    val puertoGris: Uuid,
    val gremio: Uuid,
    val lenguaMareas: Uuid,
    val agujaDelAlba: Uuid,
)

/** Campaigns with every kind of data of the format, and the helpers to send and read packages. */
internal object PortabilityFixtures {
    /**
     * A campaign with locations (one inside another), an organization with a common knowledge block copied to a PC,
     * a class, NPCs and PCs with portraits, mentions in every kind of text, every fixed link, a free relation and
     * information items.
     */
    fun seed(
        composition: Composition,
        name: String = "La Costa Rota",
    ): SeededWorld {
        val campaign = composition.campaigns.create(name, "Una costa de naufragios.").id
        return composition.inCampaign(campaign) { services ->
            val puerto =
                services.locations
                    .create(
                        NewLocation("Puerto Gris", types = listOf("puerto"), secret = "Alijo."),
                    ).location.id
            val faro =
                services.locations
                    .create(
                        NewLocation(
                            "Faro Viejo",
                            description = "Sobre ${mention("Puerto Gris", puerto)}.",
                            parentId = puerto,
                        ),
                    ).location.id
            val herrero = services.characterClasses.create("Herrero").id
            val forjador = services.characterClasses.create("Forjador de ecos").id
            services.characterClasses.update(
                forjador,
                CharacterClassChanges(Change.Keep, Change.Set("Forja con ${mention("Puerto Gris", puerto)}.")),
            )
            val gremio =
                services.organizations
                    .create(
                        NewOrganization(
                            "Gremio de Mercaderes",
                            description = "Comercian.",
                            types = listOf("gremio"),
                            secret = "Pagan a la guardia.",
                        ),
                    ).id
            services.knowledge.saveBlock(gremio, "Comercian con sal y especias.")
            val retrato =
                services.images
                    .upload("elira.png", ImageSamples.png(1))
                    .image.id
            val elira =
                services.npcs
                    .create(
                        NewNpc(
                            "Elira",
                            description = "Vive en ${mention("Puerto Gris", puerto)}.",
                            motivations = "Reabrir la forja.",
                            roles = listOf("herrera"),
                        ),
                    ).id
            services.npcs.update(elira, NpcChanges(secret = Change.Set("Debe dinero.")))
            services.npcs.setPortrait(elira, retrato)
            val varo = services.npcs.create(NewNpc("Varo", disambiguator = "el joven")).id
            val kael =
                services.playerCharacters
                    .create(
                        NewPc("Kael", player = "Marta", bonds = "Amiga de ${mention("Elira", elira)}."),
                    ).id
            services.playerCharacters.create(NewPc("Lys"))
            services.links.addFrequents(elira, puerto)
            services.links.addFrequents(varo, faro)
            services.links.addMember(gremio, elira)
            services.links.addMember(gremio, kael)
            services.links.addOperatesIn(gremio, puerto)
            services.links.setAttitude(varo, kael, AttitudeValue.entries.first(), "Le debe un favor.")
            services.links.setClass(EntityRef(EntityType.NPC, elira), herrero)
            services.links.addSpecialization(forjador, herrero)
            services.information.create(NewInfoItem("Se hereda.", "Sobre el forjador", forjador))
            services.links.addPcFrequents(kael, puerto)
            services.freeRelations.create(
                NewFreeRelation(
                    elira,
                    varo,
                    "hermana de",
                    inverseLabel = "hermano de",
                    categories = listOf("parentesco", "amistad"),
                    validity = RelationValidity.entries.last(),
                    draft = true,
                    description = "Crecieron en el puerto.",
                ),
            )
            val item =
                services.information
                    .create(
                        NewInfoItem(
                            "El faro se apagó. ${mention("Elira", elira)} lo vio.",
                            "El faro apagado",
                            elira,
                        ),
                    ).item.id
            services.information.update(item, InfoItemChanges(rumor = Change.Set(true)))
            val draft =
                services.information
                    .create(NewInfoItem("Hay una sirena en la cala."))
                    .item.id
            services.information.update(draft, InfoItemChanges(draft = Change.Set(true)))
            services.knowledge.copyToPcs(gremio, listOf(kael))
            val lengua =
                services.concepts
                    .create(
                        NewWorldConcept(
                            "Lengua de las Mareas",
                            description = "Idioma de ${mention("Puerto Gris", puerto)}.",
                            types = listOf("idioma", "tradición"),
                            secret = "Los contrabandistas la usan como clave.",
                        ),
                    ).id
            services.knowledge.saveBlock(lengua, "Se habla en toda la costa.")
            services.knowledge.copyToPcs(lengua, listOf(kael))
            services.freeRelations.create(NewFreeRelation(lengua, puerto, "se habla en", inverseLabel = "lengua de"))
            services.information.create(NewInfoItem("Nadie la escribe.", "Sobre la lengua", lengua))
            val aguja =
                services.items
                    .create(
                        NewItem(
                            "Aguja del Alba",
                            description = "Una aguja de plata que nunca pierde el norte.",
                            types = listOf("reliquia", "arma"),
                            secret = "Señala al faro apagado.",
                        ),
                    ).id
            services.freeRelations.create(NewFreeRelation(aguja, puerto, "se guarda en", inverseLabel = "guarda"))
            services.information.create(NewInfoItem("La aguja pesa menos de lo que parece.", "Sobre la aguja", aguja))
            services.links.setHolding(aguja, elira, "2.50", "kg")
            services.links.setHolding(aguja, kael, null, null)
            services.links.setLocatedIn(aguja, puerto, "0.000001", null)
            SeededWorld(campaign, elira, varo, kael, puerto, gremio, lengua, aguja)
        }
    }

    fun mention(
        name: String,
        id: Uuid,
    ): String = MentionTokens.render(name, id)

    /** The files of a zip by path, in order. */
    fun readZip(bytes: ByteArray): LinkedHashMap<String, ByteArray> {
        val files = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            generateSequence { zip.nextEntry }.forEach { files[it.name] = zip.readBytes() }
        }
        return files
    }

    fun zipOf(files: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            files.forEach { (path, bytes) ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}

/** `POST` of a package as the part `file` of a multipart body. */
internal suspend fun HttpClient.postPackage(
    path: String,
    bytes: ByteArray,
    partName: String = "file",
): HttpResponse =
    submitFormWithBinaryData(
        path,
        formData {
            append(
                partName,
                bytes,
                Headers.build {
                    append(HttpHeaders.ContentType, "application/zip")
                    append(HttpHeaders.ContentDisposition, "filename=\"paquete.zip\"")
                },
            )
        },
    )
