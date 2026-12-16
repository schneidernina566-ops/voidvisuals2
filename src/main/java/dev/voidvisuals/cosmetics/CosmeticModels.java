package dev.voidvisuals.cosmetics;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Baut die Modelle der Cosmetics aus einfarbigen Quadern (Koordinaten wie im Spielermodell:
 * Einheit = 1/16 Block, y nach unten, Rueckseite des Koerpers bei +z). Jedes Stueck wird mit einer
 * Farbe auf eine weisse Textur gezeichnet.
 */
public final class CosmeticModels {
    public enum Attach { HEAD, BODY }

    @FunctionalInterface
    public interface Anim {
        void apply(ModelPart root, float age);
    }

    public record Piece(PieceModel model, int color, Attach attach, boolean glow, Anim anim) {
    }

    /** Ein Model ohne eigene Animation; die Teile werden direkt ueber ihre Felder bewegt. */
    public static final class PieceModel extends Model<Object> {
        PieceModel(ModelPart root) {
            super(root, id -> RenderTypes.entityCutoutNoCull(id));
        }
    }

    private static final Map<String, List<Piece>> CACHE = new HashMap<>();
    private static final Anim NONE = (root, age) -> { };

    private CosmeticModels() {
    }

    public static synchronized List<Piece> get(String id) {
        return CACHE.computeIfAbsent(id, CosmeticModels::build);
    }

    // ------------------------------------------------------------ Helfer

    private static CubeListBuilder cubes() {
        return CubeListBuilder.create().texOffs(0, 0);
    }

    private static final class Mesh {
        final MeshDefinition mesh = new MeshDefinition();

        Mesh part(String name, CubeListBuilder b, PartPose pose) {
            mesh.getRoot().addOrReplaceChild(name, b, pose);
            return this;
        }

        PieceModel bake() {
            return new PieceModel(LayerDefinition.create(mesh, 64, 64).bakeRoot());
        }
    }

    private static Piece piece(Mesh m, int color, Attach a, boolean glow, Anim anim) {
        return new Piece(m.bake(), color, a, glow, anim);
    }

    private static Piece simple(String name, CubeListBuilder b, PartPose pose, int color, Attach a) {
        return piece(new Mesh().part(name, b, pose), color, a, false, NONE);
    }

    // ------------------------------------------------------------ Fluegel

    /** Fluegel: Holm plus Federreihen (immer kuerzer nach unten). Links ist negatives x. */
    private static List<Piece> wings(int spar, int feather, float[] lengths, float rowHeight, boolean glow) {
        Mesh sparMesh = new Mesh();
        Mesh featherMesh = new Mesh();
        for (int side = -1; side <= 1; side += 2) {
            String n = side < 0 ? "l" : "r";
            float first = lengths[0];
            CubeListBuilder sp = cubes().addBox(side < 0 ? -first : 0, -1f, 0f, first, 2f, 1f);
            CubeListBuilder fe = cubes();
            for (int i = 0; i < lengths.length; i++) {
                float len = lengths[i];
                fe.addBox(side < 0 ? -len : 0, i * rowHeight, 0.2f, len, rowHeight, 0.6f);
            }
            PartPose pose = PartPose.offset(side * 1.5f, 1.5f, 2.2f);
            sparMesh.part(n, sp, pose);
            featherMesh.part(n, fe, pose);
        }
        Anim flap = (root, age) -> {
            float a = 0.55f + 0.25f * (float) Math.sin(age * 0.2f);
            root.getChild("l").yRot = a;
            root.getChild("r").yRot = -a;
        };
        List<Piece> out = new ArrayList<>();
        out.add(piece(featherMesh, feather, Attach.BODY, glow, flap));
        out.add(piece(sparMesh, spar, Attach.BODY, glow, flap));
        return out;
    }

    // ------------------------------------------------------------ Aufbau je Cosmetic

    private static List<Piece> build(String id) {
        return switch (id) {
            case "angel_wings" -> wings(0xFFFFFFFF, 0xFFEFF3FF, new float[]{12, 11, 9, 7, 5}, 2.6f, false);
            case "demon_wings" -> wings(0xFF3B0A0A, 0xFF9E1B1B, new float[]{13, 11, 9, 7}, 3f, false);
            case "butterfly_wings" -> wings(0xFF7C4DFF, 0xFFFF7BD0, new float[]{14, 14, 11, 8}, 3f, false);
            case "dragon_wings" -> wings(0xFF1B3B1F, 0xFF3FA34D, new float[]{14, 12, 10, 8, 6}, 2.5f, false);
            case "void_wings" -> wings(0xFF2A0F5C, 0xFFA77BFF, new float[]{13, 12, 10, 8, 6}, 2.6f, true);

            case "halo" -> {
                Mesh m = new Mesh().part("ring", cubes()
                        .addBox(-5f, -0.5f, -5.5f, 10f, 1f, 1f)
                        .addBox(-5f, -0.5f, 4.5f, 10f, 1f, 1f)
                        .addBox(-5.5f, -0.5f, -5f, 1f, 1f, 10f)
                        .addBox(4.5f, -0.5f, -5f, 1f, 1f, 10f), PartPose.offset(0, -12f, 0));
                yield List.of(piece(m, 0xFFFFD84D, Attach.HEAD, true,
                        (root, age) -> root.y = (float) Math.sin(age * 0.1f) * 0.6f));
            }
            case "crown" -> {
                Mesh band = new Mesh().part("band", cubes()
                        .addBox(-4.5f, -10f, -4.5f, 9f, 2f, 1f)
                        .addBox(-4.5f, -10f, 3.5f, 9f, 2f, 1f)
                        .addBox(-4.5f, -10f, -3.5f, 1f, 2f, 7f)
                        .addBox(3.5f, -10f, -3.5f, 1f, 2f, 7f)
                        // Zacken
                        .addBox(-4.5f, -12.5f, -4.5f, 1f, 2.5f, 1f)
                        .addBox(3.5f, -12.5f, -4.5f, 1f, 2.5f, 1f)
                        .addBox(-4.5f, -12.5f, 3.5f, 1f, 2.5f, 1f)
                        .addBox(3.5f, -12.5f, 3.5f, 1f, 2.5f, 1f)
                        .addBox(-0.5f, -12.5f, -4.5f, 1f, 2.5f, 1f)
                        .addBox(-0.5f, -12.5f, 3.5f, 1f, 2.5f, 1f), PartPose.ZERO);
                yield List.of(piece(band, 0xFFFFC72C, Attach.HEAD, false, NONE));
            }
            case "horns" -> {
                Mesh m = new Mesh()
                        .part("l", cubes().addBox(-1f, -4f, -1f, 2f, 4f, 2f).addBox(-0.5f, -6f, -0.5f, 1f, 2f, 1f),
                                PartPose.offsetAndRotation(-3f, -8f, -1f, 0f, 0f, -0.35f))
                        .part("r", cubes().addBox(-1f, -4f, -1f, 2f, 4f, 2f).addBox(-0.5f, -6f, -0.5f, 1f, 2f, 1f),
                                PartPose.offsetAndRotation(3f, -8f, -1f, 0f, 0f, 0.35f));
                yield List.of(piece(m, 0xFFC4161C, Attach.HEAD, false, NONE));
            }
            case "cat_ears" -> {
                Mesh outer = new Mesh()
                        .part("l", cubes().addBox(-1.5f, -2.5f, -0.5f, 3f, 3f, 1f), PartPose.offset(-3f, -8.5f, 0f))
                        .part("r", cubes().addBox(-1.5f, -2.5f, -0.5f, 3f, 3f, 1f), PartPose.offset(3f, -8.5f, 0f));
                Mesh inner = new Mesh()
                        .part("l", cubes().addBox(-0.8f, -1.8f, -0.7f, 1.6f, 1.8f, 0.5f), PartPose.offset(-3f, -8.5f, -0.1f))
                        .part("r", cubes().addBox(-0.8f, -1.8f, -0.7f, 1.6f, 1.8f, 0.5f), PartPose.offset(3f, -8.5f, -0.1f));
                yield List.of(piece(outer, 0xFF2B2B33, Attach.HEAD, false, NONE),
                        piece(inner, 0xFFFF9CC4, Attach.HEAD, false, NONE));
            }
            case "bunny_ears" -> {
                Mesh outer = new Mesh()
                        .part("l", cubes().addBox(-1f, -8f, -0.5f, 2f, 8f, 1f), PartPose.offsetAndRotation(-2.2f, -8f, 0f, 0f, 0f, -0.12f))
                        .part("r", cubes().addBox(-1f, -8f, -0.5f, 2f, 8f, 1f), PartPose.offsetAndRotation(2.2f, -8f, 0f, 0f, 0f, 0.12f));
                Mesh inner = new Mesh()
                        .part("l", cubes().addBox(-0.5f, -7f, -0.7f, 1f, 6f, 0.4f), PartPose.offsetAndRotation(-2.2f, -8f, 0f, 0f, 0f, -0.12f))
                        .part("r", cubes().addBox(-0.5f, -7f, -0.7f, 1f, 6f, 0.4f), PartPose.offsetAndRotation(2.2f, -8f, 0f, 0f, 0f, 0.12f));
                yield List.of(piece(outer, 0xFFF4F4F8, Attach.HEAD, false, NONE),
                        piece(inner, 0xFFFFA8CF, Attach.HEAD, false, NONE));
            }
            case "santa_hat" -> {
                Mesh red = new Mesh()
                        .part("base", cubes().addBox(-4.5f, -11f, -4.5f, 9f, 3f, 9f), PartPose.ZERO)
                        .part("tip", cubes().addBox(-3f, -14f, -3f, 6f, 3f, 6f), PartPose.offsetAndRotation(0f, 0f, 1f, 0.25f, 0f, 0f))
                        .part("tip2", cubes().addBox(-1.5f, -16.5f, -1.5f, 3f, 2.5f, 3f), PartPose.offsetAndRotation(0f, 0f, 3f, 0.6f, 0f, 0f));
                Mesh white = new Mesh()
                        .part("brim", cubes().addBox(-5f, -9f, -5f, 10f, 1.8f, 10f), PartPose.ZERO)
                        .part("pom", cubes().addBox(-1.5f, -1.5f, -1.5f, 3f, 3f, 3f), PartPose.offset(0f, -15.5f, 5.6f));
                yield List.of(piece(red, 0xFFD41F2A, Attach.HEAD, false, NONE),
                        piece(white, 0xFFFFFFFF, Attach.HEAD, false, NONE));
            }
            case "top_hat" -> {
                Mesh black = new Mesh()
                        .part("brim", cubes().addBox(-6f, -9f, -6f, 12f, 1f, 12f), PartPose.ZERO)
                        .part("top", cubes().addBox(-4f, -17f, -4f, 8f, 8f, 8f), PartPose.ZERO);
                Mesh band = new Mesh()
                        .part("band", cubes().addBox(-4.2f, -11f, -4.2f, 8.4f, 1.6f, 8.4f), PartPose.ZERO);
                yield List.of(piece(black, 0xFF15151A, Attach.HEAD, false, NONE),
                        piece(band, 0xFFB3202A, Attach.HEAD, false, NONE));
            }
            case "void_star" -> {
                Mesh m = new Mesh().part("star", cubes()
                        .addBox(-4f, -0.5f, -0.5f, 8f, 1f, 1f)
                        .addBox(-0.5f, -4f, -0.5f, 1f, 8f, 1f)
                        .addBox(-0.5f, -0.5f, -4f, 1f, 1f, 8f)
                        .addBox(-2f, -2f, -2f, 4f, 4f, 4f), PartPose.offset(0f, -17f, 0f));
                yield List.of(piece(m, 0xFFB388FF, Attach.HEAD, true, (root, age) -> {
                    root.yRot = age * 0.08f;
                    root.y = (float) Math.sin(age * 0.12f) * 0.8f;
                }));
            }

            case "shades" -> List.of(
                    simple("glass", cubes().addBox(-4.6f, -5f, -4.8f, 9.2f, 2f, 1f), PartPose.ZERO, 0xFF0D0D12, Attach.HEAD));
            case "mustache" -> List.of(
                    simple("stache", cubes().addBox(-2.5f, -2.2f, -4.7f, 5f, 1.2f, 0.8f), PartPose.ZERO, 0xFF4A2C14, Attach.HEAD));
            case "eyepatch" -> List.of(simple("patch", cubes()
                            .addBox(0.5f, -5.3f, -4.7f, 2.8f, 2.8f, 0.8f)
                            .addBox(-4.3f, -4.6f, -4.5f, 8.6f, 0.6f, 8.6f), PartPose.ZERO,
                    0xFF111114, Attach.HEAD));

            case "backpack" -> {
                Mesh bag = new Mesh()
                        .part("bag", cubes().addBox(-4f, 1f, 2f, 8f, 10f, 4f), PartPose.ZERO);
                Mesh trim = new Mesh()
                        .part("flap", cubes().addBox(-4.2f, 1f, 2f, 8.4f, 3f, 4.2f), PartPose.ZERO)
                        .part("strap_l", cubes().addBox(-3f, 0f, -2.2f, 1f, 11f, 4.4f), PartPose.ZERO)
                        .part("strap_r", cubes().addBox(2f, 0f, -2.2f, 1f, 11f, 4.4f), PartPose.ZERO);
                yield List.of(piece(bag, 0xFF8B5A2B, Attach.BODY, false, NONE),
                        piece(trim, 0xFF5E3B1A, Attach.BODY, false, NONE));
            }
            case "jetpack" -> {
                Mesh tanks = new Mesh()
                        .part("tank_l", cubes().addBox(-4.5f, 1f, 2.3f, 3.5f, 9f, 3.5f), PartPose.ZERO)
                        .part("tank_r", cubes().addBox(1f, 1f, 2.3f, 3.5f, 9f, 3.5f), PartPose.ZERO);
                Mesh flame = new Mesh()
                        .part("flame_l", cubes().addBox(-3.8f, 10f, 2.9f, 2.2f, 3f, 2.2f), PartPose.ZERO)
                        .part("flame_r", cubes().addBox(1.6f, 10f, 2.9f, 2.2f, 3f, 2.2f), PartPose.ZERO);
                yield List.of(piece(tanks, 0xFF8E9AA6, Attach.BODY, false, NONE),
                        piece(flame, 0xFFFF9A2E, Attach.BODY, true, (root, age) -> {
                            float s = 0.8f + 0.35f * (float) Math.sin(age * 1.3f);
                            root.getChild("flame_l").yScale = s;
                            root.getChild("flame_r").yScale = s;
                        }));
            }
            default -> List.of();
        };
    }
}
