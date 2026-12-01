package br.cropmanager;

import ic2.api.crops.CropCard;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import javax.vecmath.Matrix4f;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public class SeedBagBakedModel implements IBakedModel {

    private final IBakedModel base;
    private final Map<String, IBakedModel> speciesModels;
    private final ItemOverrideList overrides;

    public SeedBagBakedModel(IBakedModel base, Map<String, IBakedModel> speciesModels) {
        this.base = base;
        Map<String, IBakedModel> wrapped = new HashMap<>(speciesModels.size());
        for (Map.Entry<String, IBakedModel> entry : speciesModels.entrySet()) {
            if (entry.getValue() != null) {
                wrapped.put(entry.getKey(), new SpeciesModel(entry.getValue(), base));
            }
        }
        this.speciesModels = Collections.unmodifiableMap(wrapped);
        this.overrides = new ItemOverrideList(Collections.emptyList()) {
            @Override
            public IBakedModel handleItemState(IBakedModel originalModel, ItemStack stack,
                                               @Nullable World world, @Nullable EntityLivingBase entity) {
                CropCard card = CropCatalog.species(stack);
                if (card != null && CropManager.ID.equals(card.getOwner())) {
                    IBakedModel custom = SeedBagBakedModel.this.speciesModels.get(card.getId());
                    if (custom != null) {
                        return custom;
                    }
                }
                return base.getOverrides().handleItemState(base, stack, world, entity);
            }
        };
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
        return base.getQuads(state, side, rand);
    }

    @Override
    public boolean isAmbientOcclusion() {
        return base.isAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return base.isGui3d();
    }

    @Override
    public boolean isBuiltInRenderer() {
        return base.isBuiltInRenderer();
    }

    @Override
    public TextureAtlasSprite getParticleTexture() {
        return base.getParticleTexture();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemCameraTransforms getItemCameraTransforms() {
        return base.getItemCameraTransforms();
    }

    @Override
    public ItemOverrideList getOverrides() {
        return overrides;
    }

    @Override
    public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
        return Pair.of(this, base.handlePerspective(type).getRight());
    }

    private static final class SpeciesModel implements IBakedModel {
        private final IBakedModel delegate;
        private final IBakedModel base;

        private SpeciesModel(IBakedModel delegate, IBakedModel base) {
            this.delegate = delegate;
            this.base = base;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side, long rand) {
            return delegate.getQuads(state, side, rand);
        }

        @Override
        public boolean isAmbientOcclusion() {
            return delegate.isAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return delegate.isGui3d();
        }

        @Override
        public boolean isBuiltInRenderer() {
            return delegate.isBuiltInRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleTexture() {
            return delegate.getParticleTexture();
        }

        @Override
        @SuppressWarnings("deprecation")
        public ItemCameraTransforms getItemCameraTransforms() {
            return base.getItemCameraTransforms();
        }

        @Override
        public ItemOverrideList getOverrides() {
            return delegate.getOverrides();
        }

        @Override
        public Pair<? extends IBakedModel, Matrix4f> handlePerspective(ItemCameraTransforms.TransformType type) {
            return Pair.of(this, base.handlePerspective(type).getRight());
        }
    }
}
