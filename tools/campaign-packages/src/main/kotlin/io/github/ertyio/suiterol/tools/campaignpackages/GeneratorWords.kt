// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.tools.campaignpackages

// The word lists the generator draws names and texts from (FR-013). They were written for this module: original,
// schematic and readable, because the generated campaigns measure scale, not literature. In a list, `_` stands for a
// space inside one entry. Never use `\ / : * ? " < > |` in a name: names become file names.

private val BLANKS = Regex("\\s+")

private fun words(text: String): List<String> = text.trim().split(BLANKS).map { it.replace('_', ' ') }

/** Name parts for people, places, groups, things and ideas. */
internal object NameWords {
    val given =
        words(
            """Alvira Brenno Casia Dorian Elvia Fabrán Galena Hilario Iria Jairo Kelda Lorán Mirelda Nerea Orsino
            Perla Quirón Rosalda Selvio Tamar Ulises Vera Wendel Xana Yago Zoraida Anselmo Berta Cirilo Dalia Egidio
            Flora Gaspar Helga Isidro Jacinta Kilian Leocadia Mauro Nilda Osmar Pía Rufo Sabina Tomás Urbano Valeria
            Wilfrido Yolanda Zacarías""",
        )
    val family =
        words(
            """Arce Bastida Cañete Dueñas Escoda Fresno Gallardo Haro Iglesias Jaramillo Lanza Mondéjar Nogales Ocaña
            Pinedo Quesada Roldán Salvatierra Tapia Urrutia Vilches Yáñez Zabala Almenar Bermejo Cordero Duarte
            Estévez Fajardo Gamboa Herrán Ibáñez Juncal Llorente Maldonado Navarro Olmedo Peñalver Quintana Ribera
            Sandoval Torrijos Uribe Valdivia Zamora Aldea Barrio Castaño Delgado Erro Frontera Galán Hontanar Lagares
            Mesa Naranjo Ortega Palomar""",
        )

    /** Phrases that complete the name of a place, a group, a thing or an idea. */
    val qualifiers =
        words(
            """de_la_Niebla del_Cuervo de_Sal de_las_Tres_Hermanas del_Molino de_la_Marea del_Alba de_Ceniza del_Eco
            de_los_Faroleros del_Ancla_Roja de_la_Sal_Blanca de_las_Gaviotas del_Último_Invierno de_la_Cantera
            del_Humo de_las_Cuerdas de_los_Tejedores del_Cerro_Hueco de_la_Vela_Rota del_Pozo_Seco de_la_Aduana
            de_los_Mercaderes de_la_Espiga del_Lobo_Gris de_las_Campanas del_Vado de_los_Ocho_Vientos de_la_Brea
            del_Alambique de_la_Ribera de_la_Luna_Corta del_Zorro de_los_Pasos_Largos de_la_Lluvia del_Camino_Viejo
            de_los_Cántaros de_la_Escarcha del_Trueno_Lejano de_la_Cal del_Vigía de_las_Salinas de_los_Pinos
            del_Pescador de_las_Hogueras del_Arrecife de_la_Gruta del_Mástil de_la_Torre_Caída de_los_Herreros
            de_la_Sequía del_Faro_Menor de_la_Costa_Baja de_los_Mil_Peldaños del_Tintorero de_las_Cenizas_Frías
            de_la_Paloma del_Almacén del_Barranco""",
        )
    val placeKinds =
        words(
            """Puerto Torre Valle Colina Isla Bosque Aldea Paso Fortín Mercado Faro Cueva Puente Muralla Mina Salinas
            Ermita Posada Plaza Cañada Risco Atalaya Cala Vega""",
        )
    val groupKinds =
        words(
            """Gremio Orden Compañía Hermandad Cofradía Liga Concejo Círculo Casa Logia Consorcio Mesnada Asamblea
            Sociedad Familia Tribunal""",
        )
    val classKinds =
        words(
            """Herrero Cartógrafo Farolero Pescador Tejedor Boticario Escriba Barquero Cantero Albañil Panadero
            Curtidor Orfebre Vigía Mensajero Cazador Pastor Molinero Alfarero Carpintero Copista Sastre Salinero
            Buhonero Carretero Músico Ensalmador Posadero Talabartero Cordelero""",
        )
    val ideaKinds =
        words(
            """Lengua Tradición Doctrina Material Calendario Fiesta Ley Leyenda Costumbre Moneda Tributo Superstición
            Canción Juego Dialecto Vino Medida Dicho""",
        )
    val thingKinds =
        words(
            """Llave Daga Candil Brújula Anillo Cuaderno Cofre Mapa Sello Campana Escudo Cuerno Medallón Báculo Espejo
            Estandarte Amuleto Sextante Collar Hacha Copa Guante Reloj Cuerda Lingote Barril Farol""",
        )
    val titleTopics =
        words(
            """El_secreto La_deuda El_rumor La_carta El_pacto La_visita El_robo La_promesa El_incendio La_herencia
            El_viaje El_hallazgo La_disputa La_cosecha El_juicio La_señal El_retraso El_contrato La_fuga
            El_naufragio""",
        )
    val titleAbout =
        words(
            """del_molinero de_la_cantera de_la_marea del_forastero de_la_viuda del_capitán del_boticario
            de_las_hermanas del_posadero del_escriba de_la_aduana del_pastor de_los_vecinos del_curtidor
            de_la_taberna del_herrero de_la_ermita del_barquero de_los_mineros del_notario de_la_comadrona
            del_guardia de_la_cofradía del_tejedor de_la_plaza del_mensajero de_la_cisterna del_cazador
            de_los_salineros del_vigía de_la_panadera de_los_gemelos del_alfarero de_la_curandera del_cartero
            del_ayuntamiento de_la_lavandera del_aprendiz de_la_escuela del_cantero de_los_pescadores
            del_carretero de_la_bodega del_organista del_sastre de_la_botica del_albañil del_viñador
            del_tabernero de_la_pastora del_maestro del_peregrino de_la_costurera del_herrador del_cordelero
            de_las_gemelas del_sacristán de_la_molinera del_leñador de_la_tejedora del_juez del_buhonero
            de_la_posadera del_arriero""",
        )
    val titleWhen =
        words(
            """en_invierno al_amanecer tras_la_cosecha en_plena_feria antes_de_la_tormenta de_madrugada
            en_primavera durante_la_vendimia al_caer_la_noche tras_el_funeral""",
        )
    val twinMarks = words("""el_viejo la_joven del_norte del_sur del_puerto de_la_sierra el_menor la_mayor""")
}

/** Phrases the texts are built from. */
internal object TextWords {
    /** Things and events with their article: they complete any verb of [verbs]. */
    val things =
        words(
            """una_deuda_antigua el_recuerdo_de_un_naufragio la_cosecha_del_último_otoño un_mapa_incompleto
            las_llaves_de_un_almacén_cerrado una_promesa_hecha_en_invierno el_ruido_de_la_marea
            un_contrato_sin_firmar la_herencia_de_una_abuela una_receta_que_nadie_recuerda el_miedo_a_las_tormentas
            la_sal_de_las_viejas_minas un_diario_sin_final la_deuda_de_un_vecino el_eco_de_una_campana_rota
            una_cicatriz_sin_explicación un_cargamento_perdido la_calma_de_los_domingos un_pozo_cegado
            las_cuentas_del_año_pasado una_canción_a_medias el_último_barco_del_día una_vieja_rivalidad
            un_acuerdo_de_palabra los_papeles_de_un_difunto una_lámpara_que_nunca_se_apaga
            el_precio_del_pan_en_invierno una_puerta_siempre_cerrada la_sombra_de_una_torre""",
        )
    val traits =
        words(
            """la_paciencia una_risa_fuerte la_desconfianza el_orgullo la_prisa una_memoria_sorprendente
            la_costumbre_de_madrugar un_humor_seco la_generosidad_a_destiempo una_manía_con_el_orden
            el_gusto_por_el_regateo un_silencio_largo""",
        )
    val personVerbs = words("Vive_pensando_en Guarda Busca Teme Recuerda Esconde Sueña_con Cobra Presume_de Habla_de")
    val placeVerbs = words("Es_famoso_por Esconde Sufre Celebra_cada_año Vive_de Recuerda Guarda")
    val groupVerbs = words("Reúne_a_quienes_buscan Vive_de Defiende Persigue Cobra Guarda")
    val thingVerbs = words("Dicen_que_guarda Se_asocia_a Fue_hallado_junto_a Recuerda Esconde")
    val ideaVerbs = words("Se_cuenta_que_explica Se_enseña_junto_a Nadie_discute Se_asocia_a Recuerda")
    val goals =
        words(
            """reabrir_el_viejo_taller pagar_lo_que_debe volver_a_casa_antes_del_invierno vengar_una_ofensa
            encontrar_a_un_hermano_perdido ahorrar_para_un_barco_propio ganarse_el_respeto_del_pueblo
            terminar_un_trabajo_que_dejó_a_medias""",
        )
    val secrets =
        words(
            """debe_dinero_a_un_prestamista oculta_un_tesoro_bajo_el_suelo vende_información_a_un_rival
            no_es_quien_dice_ser teme_una_enfermedad_que_oculta firmó_un_pacto_que_nadie_conoce
            falsifica_sellos_en_secreto sabe_dónde_naufragó_el_último_barco""",
        )
    val ownTexts =
        mapOf(
            PackageFolder.PJS to words("el_viajero la_aventurera el_recién_llegado"),
            PackageFolder.PNJS to words("la_vecina el_viejo_conocido ese_hombre la_del_mercado"),
            PackageFolder.UBICACIONES to words("el_lugar ese_rincón aquel_sitio"),
            PackageFolder.ORGANIZACIONES to words("la_hermandad esa_gente los_del_sello"),
            PackageFolder.INFORMACION to words("esa_noticia aquel_asunto"),
            PackageFolder.CLASES to words("el_oficio ese_trabajo"),
            PackageFolder.CONCEPTOS to words("esa_costumbre aquel_dicho"),
            PackageFolder.OBJETOS to words("la_pieza ese_trasto la_reliquia"),
        )
    val aliases = words("la_Zurda el_Cojo la_Sombra el_Pequeño la_Dama_Gris el_Tuerto la_Voz el_Gato")
    val connectors =
        words(
            """Se_relaciona_con Conviene_no_olvidar_a Hay_noticias_recientes_de Mantiene_tratos_con
            Nadie_olvida_a Se_habla_a_menudo_de""",
        )
    val kinds =
        mapOf(
            PackageFolder.PJS to words("pícaro guerrero clérigo mago explorador"),
            PackageFolder.PNJS to words("herrero guardia mercader sacerdote espía bardo posadero cartero"),
            PackageFolder.UBICACIONES to words("ciudad aldea fortaleza ruina puerto taberna camino"),
            PackageFolder.ORGANIZACIONES to words("gremio culto compañía familia milicia"),
            PackageFolder.CONCEPTOS to words("idioma cultura material doctrina hecho"),
            PackageFolder.OBJETOS to words("reliquia arma documento herramienta joya"),
        )
    val units = words("kg unidades m litros monedas")
    val quantities = words("1 3 0.75 12.5 100 40 0.25 7.5")
    val attitudes = words("confía neutral desconfía hostil")
    val attitudeNotes =
        words(
            """Le_debe_un_favor. No_perdona_una_ofensa_antigua. Le_cae_bien_aunque_no_lo_diga.
            Solo_habla_con_él_de_negocios.""",
        )
    val relationLabels =
        listOf(
            "conoce a" to "es conocido por",
            "debe un favor a" to "le debe un favor",
            "trabaja para" to "emplea a",
            "es rival de" to null,
            "vigila a" to "es vigilado por",
            "comercia con" to "comercia con",
            "protege a" to "es protegido por",
            "desconfía de" to null,
            "viaja con" to null,
        )
    val categories = words("amistad rivalidad comercio parentesco deuda secreto política")
    val partyRelations = words("desconocido aliado acompañante ex-acompañante enemigo")
    val states = words("vivo herido desaparecido muerto")
}
