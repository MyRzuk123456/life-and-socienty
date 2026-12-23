package dev.lifesociety.client;

import dev.lifesociety.Look;
import dev.lifesociety.world.Resident;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

/** Стандартные скины игры: женщины с тонкими руками, мужчины с обычными. */
public final class ResidentRenderer
        extends HumanoidMobRenderer<Resident, ResidentRenderer.State, HumanoidModel<ResidentRenderer.State>> {
    private static final String[] MALE = {"steve", "ari", "kai"};
    private static final String[] FEMALE = {"alex", "noor", "sunny"};

    public static final class State extends HumanoidRenderState {
        boolean female;
        boolean child;
        int skin;
        Look look;
    }

    private final HumanoidModel<State> wide;
    private final HumanoidModel<State> slim;

    public ResidentRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        wide = model;
        slim = new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM));
        addLayer(new WaistLayer<>(this, this::getTextureLocation));
        addLayer(new ChestLayer<>(this, new ChestLayer.Source<State>() {
            @Override public Look look(State state) { return state.female && !state.child ? state.look : null; }
            @Override public Identifier texture(State state) { return getTextureLocation(state); }
        }));
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(Resident entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.female = entity.female();
        state.skin = entity.skin();
        state.child = entity.child();
        state.look = Look.random(entity.getUUID().getLeastSignificantBits());
    }

    @Override
    public Identifier getTextureLocation(State state) {
        model = state.female ? slim : wide;
        String name = (state.female ? FEMALE : MALE)[Math.floorMod(state.skin, 3)];
        return Identifier.withDefaultNamespace(
                "textures/entity/player/" + (state.female ? "slim/" : "wide/") + name + ".png");
    }
}
