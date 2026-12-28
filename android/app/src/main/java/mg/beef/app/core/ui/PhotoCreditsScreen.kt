package mg.beef.app.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import mg.beef.app.R

private class PhotoCredit(
    @get:StringRes val dish: Int,
    val artist: String,
    @get:StringRes val license: Int,
    val licenseUrl: String,
    val pageUrl: String
)

private const val COMMONS_FILE = "https://commons.wikimedia.org/wiki/File:"

private val PhotoCredits = listOf(
    PhotoCredit(
        dish = R.string.credit_dish_pizza1,
        artist = "Mx. Granger",
        license = R.string.credit_license_cc0,
        licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
        pageUrl = "${COMMONS_FILE}Blaze_Pizza_1.jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_pizza2,
        artist = "David Berkowitz",
        license = R.string.credit_license_cc_by_2,
        licenseUrl = "https://creativecommons.org/licenses/by/2.0",
        pageUrl = "${COMMONS_FILE}Kale_Pizza_from_Basil_Pizza_%26_Wine_Bar.jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_pizza3,
        artist = "Mx. Granger",
        license = R.string.credit_license_cc0,
        licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
        pageUrl = "${COMMONS_FILE}Blaze_Pizza_2.jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_burger1,
        artist = "Max Slowik",
        license = R.string.credit_license_cc_by_2,
        licenseUrl = "https://creativecommons.org/licenses/by/2.0",
        pageUrl = "${COMMONS_FILE}Crown_Burger_Plus_hamburger_and_fries.jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_burger2,
        artist = "Guilhem Vellut from Paris, France",
        license = R.string.credit_license_cc_by_2,
        licenseUrl = "https://creativecommons.org/licenses/by/2.0",
        pageUrl = "${COMMONS_FILE}Hamburger_%22Return_of_the_Cowboy%22,_PNY_Faubourg_Saint-Denis,_October_2016_004.jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_brochettes1,
        artist = "Benoît Prieur",
        license = R.string.credit_license_cc0,
        licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
        pageUrl = "${COMMONS_FILE}BBQ_brochettes_malgr%C3%A9_la_pluie.jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_brochettes2,
        artist = "Benoît Prieur",
        license = R.string.credit_license_cc0,
        licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
        pageUrl = "${COMMONS_FILE}Barbec%27_brochettes.jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_langoustes,
        artist = "Benoît Prieur",
        license = R.string.credit_license_cc0,
        licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
        pageUrl = "${COMMONS_FILE}Brochette_de_la_mer_au_restaurant_Le_Saladier_%C3%A0_Villefranche-sur-Sa%C3%B4ne.JPG"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_brochettes3,
        artist = "Benoît Prieur",
        license = R.string.credit_license_cc0,
        licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/deed.en",
        pageUrl = "${COMMONS_FILE}Brochettes_de_b%C5%93uf_hach%C3%A9,_ail,_sel,_apr%C3%A8s_cuisson_au_barbecue.jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_samosas,
        artist = "Miansari66",
        license = R.string.credit_license_public_domain,
        licenseUrl = "https://commons.wikimedia.org/wiki/Help:Public_domain",
        pageUrl = "${COMMONS_FILE}Samosa_fried.JPG"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_curry,
        artist = "T.Tseng",
        license = R.string.credit_license_cc_by_2,
        licenseUrl = "https://creativecommons.org/licenses/by/2.0",
        pageUrl = "${COMMONS_FILE}Butter_chicken_curry,_chana_masala,_garlic_naan,_samosa_(24536534723).jpg"
    ),
    PhotoCredit(
        dish = R.string.credit_dish_pates,
        artist = "Missvain",
        license = R.string.credit_license_cc_by_4,
        licenseUrl = "https://creativecommons.org/licenses/by/4.0",
        pageUrl = "${COMMONS_FILE}Pasta_-_Bistro_Don_Giovanni_-_Sarah_Stierch_2018_01.jpg"
    )
)

/** Liste des auteurs et licences des photos d'illustration. */
@Composable
fun PhotoCreditsScreen(onClose: () -> Unit, modifier: Modifier = Modifier) {
    PageFrame(stringResource(R.string.photo_credits_title), onClose, modifier) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "intro") {
                Text(stringResource(R.string.photo_credits_intro), color = ColorPair.SECONDARY.foreground)
            }
            items(PhotoCredits, key = { it.pageUrl }) { credit ->
                CreditItem(credit)
            }
        }
    }
}

@Composable
private fun CreditItem(credit: PhotoCredit) {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(credit.dish), fontWeight = FontWeight.SemiBold)
        Text(credit.artist, color = ColorPair.SECONDARY.foreground)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            CreditLink(stringResource(R.string.photo_credits_source)) { uriHandler.openUri(credit.pageUrl) }
            CreditLink(stringResource(credit.license)) { uriHandler.openUri(credit.licenseUrl) }
        }
    }
}

@Composable
private fun CreditLink(label: String, onOpen: () -> Unit) {
    Text(
        text = label,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .clickable(onClick = onOpen)
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .padding(vertical = 12.dp)
    )
}
