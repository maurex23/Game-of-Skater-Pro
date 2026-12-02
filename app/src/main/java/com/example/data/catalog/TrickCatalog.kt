package com.example.data.catalog

import com.example.data.model.SkateTrick
import com.example.data.model.TrickCategory

object TrickCatalog {
    val allTricks: List<SkateTrick> = listOf(
        // === SOLO (Flatground) ===
        SkateTrick("ollie", "Ollie", TrickCategory.SOLO, 1, 100, "Bata firme o tail no chão e deslize o pé da frente até o nose."),
        SkateTrick("shuvit", "Shuvit", TrickCategory.SOLO, 1, 150, "Gire o shape 180° com o pé de trás mantendo os ombros alinhados."),
        SkateTrick("fs_180", "Frontside 180", TrickCategory.SOLO, 1, 200, "Gire os ombros para o lado aberto antes do pop."),
        SkateTrick("bs_180", "Backside 180", TrickCategory.SOLO, 2, 250, "Olhe por cima do ombro na direção do giro ao puxar o ollie."),
        SkateTrick("pop_shuvit", "Pop Shuvit", TrickCategory.SOLO, 2, 250, "Dê um pop nítido antes de girar 180° para manter o skate no pé."),
        SkateTrick("kickflip", "Kickflip", TrickCategory.SOLO, 2, 350, "Chute na diagonal do nose com o peito do pé para girar limpo."),
        SkateTrick("heelflip", "Heelflip", TrickCategory.SOLO, 2, 350, "Empurre com o calcanhar na borda oposta do nose."),
        SkateTrick("fakie_bigspin", "Fakie Bigspin", TrickCategory.SOLO, 3, 450, "Combine 360 shuvit em fakie acompanhando o corpo 180°."),
        SkateTrick("varial_kickflip", "Varial Kickflip", TrickCategory.SOLO, 3, 500, "Misture pop shuvit com um chute leve de kickflip."),
        SkateTrick("nollie_shuvit", "Nollie Pop Shuvit", TrickCategory.SOLO, 3, 450, "Bata o nose para frente e deixe o giro acontecer sob você."),
        SkateTrick("treflip", "360 Flip (Treflip)", TrickCategory.SOLO, 4, 750, "Scoop forte no tail com o pé de trás + toque leve de flip."),
        SkateTrick("hardflip", "Hardflip", TrickCategory.SOLO, 4, 800, "Pop vertical e abra as pernas para o shape passar entre elas."),
        SkateTrick("inward_heelflip", "Inward Heelflip", TrickCategory.SOLO, 4, 850, "Backside shuvit + heelflip no mesmo tempo do pop."),
        SkateTrick("nollie_kickflip", "Nollie Kickflip", TrickCategory.SOLO, 4, 700, "Bata o nose firme e chute rápido para a frente."),
        SkateTrick("laser_flip", "Laser Flip", TrickCategory.SOLO, 5, 1100, "Frontside 360 shuvit com heelflip — exige scoop máximo."),
        SkateTrick("switch_treflip", "Switch 360 Flip", TrickCategory.SOLO, 5, 1250, "Execute na base trocada mantendo o eixo centrado no ar."),
        SkateTrick("double_kickflip", "Double Kickflip", TrickCategory.SOLO, 5, 1000, "Pop alto e espere as duas voltas completas antes do catch."),

        // === BORDA (Ledge / Manual / Box) ===
        SkateTrick("manual", "Manual", TrickCategory.BORDA, 1, 150, "Equilibre nos dois eixos traseiros flexionando os joelhos."),
        SkateTrick("nose_manual", "Nose Manual", TrickCategory.BORDA, 2, 250, "Transfira o peso sobre os parafusos da frente sem raspar o nose."),
        SkateTrick("boardslide_box", "Boardslide na Borda", TrickCategory.BORDA, 2, 300, "Encaixe o meio do shape perpendicular à quina da borda."),
        SkateTrick("noseslide", "Noseslide", TrickCategory.BORDA, 2, 350, "Suba o nose sobre a borda travando o truck da frente."),
        SkateTrick("tailslide", "Tailslide", TrickCategory.BORDA, 3, 500, "Gire 90° e trave o tail deslizando paralelo à borda."),
        SkateTrick("kickflip_manual", "Kickflip to Manual", TrickCategory.BORDA, 4, 850, "Faça o catch direto nos parafusos de trás sem encostar o front."),
        SkateTrick("bs_lipslide", "Backside Lipslide", TrickCategory.BORDA, 4, 800, "Passe o eixo traseiro por cima da borda antes de deslizar."),
        SkateTrick("bluntslide_ledge", "Bluntslide", TrickCategory.BORDA, 5, 1150, "Encaixe as rodas traseiras no topo da borda com o tail apoiado."),
        SkateTrick("noseblunt_slide", "Noseblunt Slide", TrickCategory.BORDA, 5, 1300, "Passe todo o corpo sobre a borda travando o nose vertical."),

        // === GRIND (Corrimão / Borda Grind) ===
        SkateTrick("fifty_fifty", "50-50 Grind", TrickCategory.GRIND, 1, 200, "Encaixe os dois trucks alinhados ao longo da borda ou rail."),
        SkateTrick("boardslide_rail", "Boardslide no Corrimão", TrickCategory.GRIND, 2, 350, "Mantenha o centro de gravidade bem no meio do corrimão."),
        SkateTrick("five_oh", "5-0 Grind", TrickCategory.GRIND, 2, 350, "Deslize apenas no truck de trás como um manual sobre a borda."),
        SkateTrick("nosegrind", "Nosegrind", TrickCategory.GRIND, 3, 500, "Trave apenas o truck da frente mantendo o tail elevado."),
        SkateTrick("crooked_grind", "Crooked Grind", TrickCategory.GRIND, 3, 550, "Incline o nosegrind em ângulo para travar o truck na quina."),
        SkateTrick("smith_grind", "Smith Grind", TrickCategory.GRIND, 4, 800, "Desça a frente do shape ao lado do rail enquanto o truck traseiro desliza."),
        SkateTrick("feeble_grind", "Feeble Grind", TrickCategory.GRIND, 4, 750, "Apoie o truck de trás no rail deixando a parte da frente cruzar por cima."),
        SkateTrick("overcrook", "Overcrook Grind", TrickCategory.GRIND, 5, 1100, "Cruze o nose para o lado oposto do corrimão travando o crook."),
        SkateTrick("salad_grind", "Salad Grind", TrickCategory.GRIND, 5, 1150, "5-0 grind torcido em ângulo invertido ao do Smith."),

        // === AÉREO (Air / Grab) ===
        SkateTrick("ollie_gap", "Ollie no Gap", TrickCategory.AEREO, 1, 200, "Embale na rampa de saída e acompanhe a inclinação com os joelhos."),
        SkateTrick("indy_grab", "Indy Grab", TrickCategory.AEREO, 2, 350, "Pegue a borda interna do shape com a mão de trás no pico do voo."),
        SkateTrick("melon_grab", "Melon Grab", TrickCategory.AEREO, 2, 350, "Agarre a borda de trás do skate com a mão da frente."),
        SkateTrick("mute_grab", "Mute Grab", TrickCategory.AEREO, 3, 500, "Alcance a borda frontal dos dedos com a mão da frente no ar."),
        SkateTrick("method_air", "Method Air", TrickCategory.AEREO, 3, 600, "Melon grab puxando o shape para trás com estilo e joelhos dobrados."),
        SkateTrick("stalefish", "Stalefish Grab", TrickCategory.AEREO, 4, 750, "Passe a mão de trás por fora para segurar a borda do calcanhar."),
        SkateTrick("benihana", "Benihana", TrickCategory.AEREO, 4, 850, "Tire o pé de trás do tail enquanto segura o tail no ar."),
        SkateTrick("madonna", "Madonna", TrickCategory.AEREO, 5, 1200, "Tire o pé da frente esticado com nose grab no topo do aéreo."),
        SkateTrick("christ_air", "Christ Air", TrickCategory.AEREO, 5, 1350, "Segure o shape ao lado do corpo e abra os braços no pico do voo."),

        // === TRANSITION (Rampa / Bowl / Halfpipe) ===
        SkateTrick("drop_in", "Drop-in na Rampa", TrickCategory.TRANSITION, 1, 150, "Pise forte no nose e jogue o peso para frente acompanhando a descida."),
        SkateTrick("kickturn_ramp", "Backside Kickturn", TrickCategory.TRANSITION, 1, 150, "Suba até perto do coping, gire os ombros 180° e volte de frente."),
        SkateTrick("rock_to_fakie", "Rock to Fakie", TrickCategory.TRANSITION, 2, 300, "Passe o eixo da frente sobre o coping e volte descendo de fakie."),
        SkateTrick("axle_stall", "Axle Stall", TrickCategory.TRANSITION, 2, 350, "Suba até o coping e trave os dois trucks em 50-50 antes de dropar."),
        SkateTrick("rock_n_roll", "Rock 'n' Roll", TrickCategory.TRANSITION, 3, 500, "Encoste o meio no coping e gire 180° de volta para a transição."),
        SkateTrick("tail_stall", "Tail Stall", TrickCategory.TRANSITION, 3, 450, "Pise no coping com o tail em fakie e drope de volta para frente."),
        SkateTrick("blunt_to_fakie", "Blunt to Fakie", TrickCategory.TRANSITION, 4, 850, "Trave as rodas de trás no coping e dê um pop para voltar de fakie."),
        SkateTrick("disaster_transition", "Backside Disaster", TrickCategory.TRANSITION, 4, 900, "Dê um ollie 180° travando o meio do shape no coping e volte."),
        SkateTrick("mctwist", "McTwist (540°)", TrickCategory.TRANSITION, 5, 1500, "Backside 540° invertido com mute grab saindo alto da transição.")
    )

    fun filterTricks(
        levels: Set<Int>,
        categories: Set<TrickCategory>
    ): List<SkateTrick> {
        return allTricks.filter { trick ->
            (levels.isEmpty() || trick.level in levels) &&
                (categories.isEmpty() || trick.category in categories)
        }
    }

    fun tricksUpToLevel(
        maxLevel: Int,
        categories: Set<TrickCategory>
    ): List<SkateTrick> {
        return allTricks.filter { trick ->
            trick.level <= maxLevel &&
                (categories.isEmpty() || trick.category in categories)
        }
    }
}
