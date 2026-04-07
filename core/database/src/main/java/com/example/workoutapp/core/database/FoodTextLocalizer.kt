package com.example.workoutapp.core.database

internal object FoodTextLocalizer {
    fun nameText(raw: String): CatalogLocalizedText = CatalogLocalizedText(en = raw, zh = nameMap[raw] ?: raw)

    fun servingLabelText(raw: String): CatalogLocalizedText = CatalogLocalizedText(en = raw, zh = servingLabelMap[raw] ?: raw)

    fun placeholderLabelText(raw: String): CatalogLocalizedText = CatalogLocalizedText(en = raw, zh = placeholderLabelMap[raw] ?: raw)

    private val nameMap =
        mapOf(
            "Chicken Breast" to "\u9e21\u80f8\u8089",
            "Salmon" to "\u4e09\u6587\u9c7c",
            "Firm Tofu" to "\u5317\u8c46\u8150",
            "Egg" to "\u9e21\u86cb",
            "Tuna Can" to "\u91d1\u67aa\u9c7c\u7f50\u5934",
            "Shrimp" to "\u867e\u4ec1",
            "Cooked Rice" to "\u7c73\u996d",
            "Oats" to "\u71d5\u9ea6",
            "Sweet Potato" to "\u7ea2\u85af",
            "Whole Wheat Bread" to "\u5168\u9ea6\u9762\u5305",
            "Quinoa" to "\u85dc\u9ea6",
            "Broccoli" to "\u897f\u5170\u82b1",
            "Spinach" to "\u83e0\u83dc",
            "Tomato" to "\u756a\u8304",
            "Mixed Salad" to "\u7efc\u5408\u6c99\u62c9\u83dc",
            "Banana" to "\u9999\u8549",
            "Apple" to "\u82f9\u679c",
            "Blueberries" to "\u84dd\u8393",
            "Greek Yogurt" to "\u5e0c\u814a\u9178\u5976",
            "Low Fat Milk" to "\u4f4e\u8102\u725b\u5976",
            "Avocado" to "\u725b\u6cb9\u679c",
            "Almonds" to "\u674f\u4ec1",
            "Americano" to "\u7f8e\u5f0f\u5496\u5561",
            "Protein Shake" to "\u86cb\u767d\u5976\u6614",
            "Trail Mix Bar" to "\u575a\u679c\u80fd\u91cf\u68d2",
            "Rice Cake Pack" to "\u7c73\u997c\u5c0f\u5305",
            "Chicken Rice Box" to "\u9e21\u80f8\u8089\u7c73\u996d\u4fbf\u5f53",
            "Salmon Poke Bowl" to "\u4e09\u6587\u9c7c\u6ce2\u5947\u996d",
            "Yogurt Oat Parfait" to "\u9178\u5976\u71d5\u9ea6\u676f",
            "Tofu Quinoa Bowl" to "\u8c46\u8150\u85dc\u9ea6\u7897",
        )

    private val servingLabelMap =
        mapOf(
            "120 g serving" to "\u0031\u0032\u0030\u514b\u4e00\u4efd",
            "100 g serving" to "\u0031\u0030\u0030\u514b\u4e00\u4efd",
            "150 g serving" to "\u0031\u0035\u0030\u514b\u4e00\u4efd",
            "1 egg" to "\u0031\u4e2a\u9e21\u86cb",
            "1 small can" to "\u0031\u5c0f\u7f50",
            "1 bowl" to "\u0031\u7897",
            "50 g serving" to "\u0035\u0030\u514b\u4e00\u4efd",
            "1 medium potato" to "\u0031\u4e2a\u4e2d\u7b49\u5927\u5c0f\u7ea2\u85af",
            "2 slices" to "\u0032\u7247",
            "1 banana" to "\u0031\u6839\u9999\u8549",
            "1 apple" to "\u0031\u4e2a\u82f9\u679c",
            "200 g cup" to "\u0032\u0030\u0030\u514b\u4e00\u676f",
            "250 ml glass" to "\u0032\u0035\u0030\u6beb\u5347\u4e00\u676f",
            "Half avocado" to "\u534a\u4e2a\u725b\u6cb9\u679c",
            "1 handful" to "\u0031\u5c0f\u628a",
            "350 ml cup" to "\u0033\u0035\u0030\u6beb\u5347\u4e00\u676f",
            "1 bottle" to "\u0031\u74f6",
            "1 bar" to "\u0031\u6761",
            "2 rice cakes" to "\u0032\u7247\u7c73\u997c",
            "1 box" to "\u0031\u76d2",
            "1 cup" to "\u0031\u676f",
        )

    private val placeholderLabelMap =
        mapOf(
            "Lean protein" to "\u7626\u8089\u86cb\u767d",
            "Omega protein" to "\u4f18\u8d28\u8102\u80aa\u86cb\u767d",
            "Plant protein" to "\u690d\u7269\u86cb\u767d",
            "Daily protein" to "\u65e5\u5e38\u86cb\u767d",
            "Portable protein" to "\u4fbf\u643a\u86cb\u767d",
            "Light seafood protein" to "\u6e05\u723d\u6d77\u9c9c\u86cb\u767d",
            "Base carb" to "\u57fa\u7840\u4e3b\u98df",
            "Training carb" to "\u8bad\u7ec3\u4e3b\u98df",
            "Light carb" to "\u8f7b\u8d1f\u62c5\u4e3b\u98df",
            "Quick carb" to "\u5feb\u6377\u4e3b\u98df",
            "Balanced grain" to "\u5747\u8861\u8c37\u7269",
            "High fiber veg" to "\u9ad8\u7ea4\u7ef4\u852c\u83dc",
            "Leafy veg" to "\u7eff\u53f6\u852c\u83dc",
            "Fresh veg" to "\u65b0\u9c9c\u852c\u83dc",
            "Salad base" to "\u6c99\u62c9\u5e95\u83dc",
            "Workout fruit" to "\u8bad\u7ec3\u6c34\u679c",
            "Daily fruit" to "\u65e5\u5e38\u6c34\u679c",
            "Berry fruit" to "\u6d46\u679c\u6c34\u679c",
            "Protein dairy" to "\u9ad8\u86cb\u767d\u4e73\u5236\u54c1",
            "Milk" to "\u725b\u5976",
            "Healthy fat" to "\u5065\u5eb7\u8102\u80aa",
            "Nut snack" to "\u575a\u679c\u52a0\u9910",
            "Zero sugar drink" to "\u65e0\u7cd6\u996e\u54c1",
            "Recovery drink" to "\u6062\u590d\u996e\u54c1",
            "Snack" to "\u96f6\u98df\u52a0\u9910",
            "Light carb snack" to "\u8f7b\u4e3b\u98df\u96f6\u98df",
            "Ready meal" to "\u5373\u98df\u5065\u8eab\u9910",
            "Balanced meal" to "\u5747\u8861\u5957\u9910",
            "Portable breakfast" to "\u4fbf\u643a\u65e9\u9910",
            "Plant based meal" to "\u690d\u7269\u57fa\u5957\u9910",
        )
}
