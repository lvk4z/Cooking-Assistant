package com.example.cookingassistant.data

class RecipeRepository {

    fun getAll(): List<Recipe> = listOf(
        Recipe(
            id = 1,
            title = "Jajecznica",
            ingredients = listOf(
                Ingredient("3 jajka", listOf("jajko", "jajka", "jajek", "jaj")),
                Ingredient("10 gramów masła", listOf("masło", "masła", "masłem")),
                Ingredient("sól do smaku", listOf("sól", "soli")),
                Ingredient("pieprz do smaku", listOf("pieprz", "pieprzu"))
            ),
            steps = listOf(
                Step("Rozbij jajka do miski"),
                Step("Dobrze wymieszaj jajka"),
                Step("Rozgrzej masło na patelni", timerSeconds = 60),
                Step("Wlej jajka na patelnię"),
                Step("Mieszaj przez 3-4 minuty", timerSeconds = 180),
                Step("Dopraw solą i pieprzem do smaku")
            )
        ),
        Recipe(
            id = 2,
            title = "Naleśniki",
            ingredients = listOf(
                Ingredient("200 gramów mąki", listOf("mąka", "mąki", "mąkę")),
                Ingredient("300 mililitrów mleka", listOf("mleko", "mleka", "mleku")),
                Ingredient("2 jajka", listOf("jajko", "jajka", "jajek", "jaj")),
                Ingredient("szczypta soli", listOf("sól", "soli")),
                Ingredient("1 łyżeczka cukru", listOf("cukier", "cukru")),
                Ingredient("10 gramów masła", listOf("masło", "masła", "masłem"))
            ),
            steps = listOf(
                Step("Przygotuj miskę i wymieszaj mąkę, mleko i jajka"),
                Step("Dodaj szczyptę soli i łyżeczkę cukru do ciasta"),
                Step("Rozgrzej patelnię z masłem", timerSeconds = 90),
                Step("Wlej ciasto i rozprowadź na patelni"),
                Step("Smaż naleśnik przez 2 minuty", timerSeconds = 120),
                Step("Przewróć naleśnik i smaż drugą stronę", timerSeconds = 60),
                Step("Przełóż gotowy naleśnik na talerz")
            )
        ),
        Recipe(
            id = 3,
            title = "Makaron z sosem pomidorowym",
            ingredients = listOf(
                Ingredient("2 litry wody", listOf("woda", "wody", "wodę")),
                Ingredient("200 gramów makaronu", listOf("makaron", "makaronu")),
                Ingredient("1 cebula", listOf("cebula", "cebuli", "cebulę")),
                Ingredient("1 łyżka oleju", listOf("olej", "oleju")),
                Ingredient("400 gramów przecieru pomidorowego", listOf("przecier", "przecieru")),
                Ingredient("2 ząbki czosnku", listOf("czosnek", "czosnku")),
                Ingredient("1 łyżeczka oregano", listOf("oregano")),
                Ingredient("sól do smaku", listOf("sól", "soli"))
            ),
            steps = listOf(
                Step("Zagotuj wodę w garnku", timerSeconds = 300),
                Step("Dodaj sól i wrzuć makaron"),
                Step("Gotuj makaron przez 10-12 minut", timerSeconds = 660),
                Step("Na patelni przesmaż cebulę na oleju", timerSeconds = 180),
                Step("Dodaj przecier pomidorowy"),
                Step("Dodaj czosnek, oregano i sól"),
                Step("Dusić sos przez 5 minut", timerSeconds = 300),
                Step("Odsącz makaron i dodaj do sosu"),
                Step("Wymieszaj i podawaj")
            )
        )
    )

    fun getById(id: Int): Recipe? = getAll().find { it.id == id }
}
