/*
 * Tests of the handbook's contents against the items and the lang files
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.item.Handbook;
import dev.execant.torsion.item.Handbook.Chapter;
import dev.execant.torsion.item.Handbook.Page;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

final class HandbookTests {
    static final int MAX_TICKS = 20;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "handbook_pages_have_icons_and_text_in_both_languages", HandbookTests::pages,
            "handbook_covers_every_block", HandbookTests::blocks);

    private HandbookTests() {
    }

    private static JsonObject lang(String name) {
        try (InputStream in = HandbookTests.class.getResourceAsStream("/assets/torsion/lang/" + name + ".json");
                Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("cannot read lang " + name, e);
        }
    }

    /* Every key a chapter and its pages show */
    private static List<String> keys(Chapter c) {
        List<String> keys = new ArrayList<>(List.of(Handbook.KEY + "chapter." + c.name(),
                Handbook.KEY + "chapter." + c.name() + ".intro"));
        for (Page p : c.pages()) {
            keys.add(Handbook.KEY + "page." + p.key());
            if (p.titled()) {
                keys.add(Handbook.KEY + "page." + p.key() + ".title");
            }
        }
        return keys;
    }

    private static void pages(GameTestHelper h) {
        List<JsonObject> langs = List.of(lang("en_us"), lang("pt_br"));
        List<String> missing = new ArrayList<>();
        for (Chapter c : Handbook.CHAPTERS) {
            for (String key : keys(c)) {
                for (JsonObject l : langs) {
                    if (!l.has(key)) {
                        missing.add(key);
                    }
                }
            }
            List<String> icons = new ArrayList<>(List.of(c.icon()));
            for (Page p : c.pages()) {
                icons.add(p.icon());
                icons.addAll(p.covers());
            }
            for (String icon : icons) {
                if (Handbook.icon(icon) == Items.AIR) {
                    missing.add("item " + icon);
                }
            }
        }
        h.assertTrue(missing.isEmpty(), "missing: " + missing);
        h.succeed();
    }

    private static void blocks(GameTestHelper h) {
        Set<Item> covered = new HashSet<>();
        for (Chapter c : Handbook.CHAPTERS) {
            for (Page p : c.pages()) {
                p.covers().forEach(id -> covered.add(Handbook.icon(id)));
            }
        }
        List<String> missing = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(Torsion.MODID) && item instanceof BlockItem && !covered.contains(item)) {
                missing.add(id.getPath());
            }
        }
        h.assertTrue(missing.isEmpty(), "no page covers " + missing);
        h.succeed();
    }
}
