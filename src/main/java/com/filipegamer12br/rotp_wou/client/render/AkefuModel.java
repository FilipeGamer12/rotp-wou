package com.filipegamer12br.rotp_wou.client.render;

import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.model.ModelRenderer;

/** Satoru Akefu: corpo humano comum, com chapéu, jaleco e bengala. */
public class AkefuModel extends BipedModel<WonderOfYouEntity> {

    public AkefuModel() {
        super(RenderType::entityCutoutNoCull, 0.0F, 0.0F, 64, 64);

        ModelRenderer brim = new ModelRenderer(this, 0, 32);
        brim.addBox(-6.0F, -7.0F, -6.0F, 12.0F, 1.0F, 12.0F, 0.0F);
        head.addChild(brim);
        ModelRenderer crown = new ModelRenderer(this, 0, 45);
        crown.addBox(-4.0F, -11.0F, -4.0F, 8.0F, 4.0F, 8.0F, 0.3F);
        head.addChild(crown);

        ModelRenderer coat = new ModelRenderer(this, 32, 50);
        coat.addBox(-4.0F, 11.5F, -2.0F, 8.0F, 6.0F, 4.0F, 0.4F);
        body.addChild(coat);

        ModelRenderer cane = new ModelRenderer(this, 56, 32);
        cane.setPos(-1.0F, 9.5F, 0.0F);
        cane.addBox(-0.5F, 0.0F, -0.5F, 1.0F, 12.0F, 1.0F, 0.0F);
        ModelRenderer handle = new ModelRenderer(this, 48, 45);
        handle.addBox(-0.5F, -1.0F, -2.5F, 1.0F, 1.0F, 4.0F, 0.0F);
        cane.addChild(handle);
        rightArm.addChild(cane);
    }
}
