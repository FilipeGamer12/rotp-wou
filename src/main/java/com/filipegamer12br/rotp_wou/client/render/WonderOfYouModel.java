package com.filipegamer12br.rotp_wou.client.render;

import com.github.standobyte.jojo.action.stand.StandEntityAction;
import com.github.standobyte.jojo.client.render.entity.model.stand.HumanoidStandModel;
import com.github.standobyte.jojo.client.render.entity.pose.*;
import com.filipegamer12br.rotp_wou.entity.WonderOfYouEntity;
import com.github.standobyte.jojo.client.render.entity.pose.anim.PosedActionAnimation;
import com.github.standobyte.jojo.entity.stand.StandPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.math.MathHelper;


public class WonderOfYouModel extends HumanoidStandModel<WonderOfYouEntity> {

    private static final String[] ANIMATED_PARTS = {
            "root", "head", "body", "torso", "badges", "skarf", "scarfEdge1", "scarfEdge2", "bone", "bone2", "bone3", "bone4",
            "rightArm", "rightForeArm", "stick", "leftArm", "leftForeArm",
            "rightLeg", "rightLowerLeg", "leftLeg", "leftLowerLeg"
    };

    ModelRenderer stick;
    ModelRenderer bone;
    ModelRenderer bone2;
    ModelRenderer bone3;
    ModelRenderer bone4;
    ModelRenderer scarfEdge2;
    ModelRenderer skarf;

    public WonderOfYouModel() {
        super();
    }

    /** Mistura as poses de repouso e de andar, para que uma passe para a outra sem saltos. */
    @Override
    public void setupAnim(WonderOfYouEntity entity, float walkAnimPos, float walkAnimSpeed, float ticks,
            float yRotationOffset, float xRotation) {
        float walk = entity.getStandPose() == StandPose.IDLE && !isFirstPersonView(entity) && !entity.getCurrentTask().isPresent()
                ? entity.getWalkBlend(ticks - entity.tickCount) : 0;
        if (walk <= 0) {
            super.setupAnim(entity, walkAnimPos, walkAnimSpeed, ticks, yRotationOffset, xRotation);
            return;
        }

        float[][] walkPose = new float[ANIMATED_PARTS.length][];
        entity.setPosingWalk(true);
        try {
            super.setupAnim(entity, walkAnimPos, walkAnimSpeed, ticks, yRotationOffset, xRotation);
        } finally {
            entity.setPosingWalk(false);
        }
        for (int i = 0; i < ANIMATED_PARTS.length; i++) {
            ModelRenderer part = getModelPart(ANIMATED_PARTS[i]);
            if (part != null) {
                walkPose[i] = new float[] { part.xRot, part.yRot, part.zRot, part.x, part.y, part.z };
            }
        }

        super.setupAnim(entity, walkAnimPos, walkAnimSpeed, ticks, yRotationOffset, xRotation);
        for (int i = 0; i < ANIMATED_PARTS.length; i++) {
            ModelRenderer part = getModelPart(ANIMATED_PARTS[i]);
            if (part != null && walkPose[i] != null) {
                part.xRot = MathHelper.lerp(walk, part.xRot, walkPose[i][0]);
                part.yRot = MathHelper.lerp(walk, part.yRot, walkPose[i][1]);
                part.zRot = MathHelper.lerp(walk, part.zRot, walkPose[i][2]);
                part.x = MathHelper.lerp(walk, part.x, walkPose[i][3]);
                part.y = MathHelper.lerp(walk, part.y, walkPose[i][4]);
                part.z = MathHelper.lerp(walk, part.z, walkPose[i][5]);
            }
        }
    }

    /** Em primeira pessoa no controle remoto, andar não mexe os braços na tela. */
    private static boolean isFirstPersonView(WonderOfYouEntity entity) {
        Minecraft mc = Minecraft.getInstance();
        return mc.getCameraEntity() == entity && mc.options.getCameraType().isFirstPerson();
    }

    @Override
    protected RotationAngle[][] initSummonPoseRotations() {
        return new RotationAngle[][] {
                new RotationAngle[] {

                        // Cabeça (head)
                        RotationAngle.fromDegrees(head, 20, 0, 0),

                        // Perna Direita (rightLeg)
                        RotationAngle.fromDegrees(rightLeg, -9.04899, 27.75176, 3.58967),

                        // Perna Inferior Direita (rightLowerLeg)
                        RotationAngle.fromDegrees(rightLowerLeg, 10.05018, -2.28783, -1.41995),

                        // Perna Esquerda (leftLeg)
                        RotationAngle.fromDegrees(leftLeg, 4.83663, -30.52598, -5.52472),

                        // Perna Inferior Esquerda (leftLowerLeg)
                        RotationAngle.fromDegrees(leftLowerLeg, 2.5, 0.0, 0.0),

                        // Braço Direito (rightArm)
                        RotationAngle.fromDegrees(rightArm, -0.37572, -44.96077, 12.26971),

                        // Antebraço Direito (rightForeArm)
                        RotationAngle.fromDegrees(rightForeArm, 0.0, 80.0, 25.0),

                        // Braço Esquerdo (leftArm)
                        RotationAngle.fromDegrees(leftArm, -110.00473, 0.21782, -2.4905),

                        // Antebraço Esquerdo (leftForeArm)
                        RotationAngle.fromDegrees(leftForeArm, -52.4645, 1.37156, 4.70861),

                        // Torso
                        RotationAngle.fromDegrees(torso, 2.5, 0.0, 0.0),

                        // Stick (stick)
                        RotationAngle.fromDegrees(stick, 17.9897F, 50.4958F, 91.7697F),

                        // Bone (bone)
                        RotationAngle.fromDegrees(bone, 7.5, 0.0, 0.0),

                        // Bone2 (bone2)
                        RotationAngle.fromDegrees(bone2, -0.00097, -1.30363, -4.91487),

                        // Scarf Edge 2 (scarfEdge2)
                        RotationAngle.fromDegrees(scarfEdge2, 2.0, 0.0, 0.0),

                        // Bone3 (bone3)
                        RotationAngle.fromDegrees(bone3, 0.0, 0.0, 1.0),

                        // Bone4 (bone4)
                        RotationAngle.fromDegrees(bone4, -5.0, 0.0, 0.0),

                        // Skarf (skarf)
                        RotationAngle.fromDegrees(skarf, 0.0, 0.0, -0.5)

                }
        };
    }

    @Override
    protected ModelPose<WonderOfYouEntity> initIdlePose() {
        return new ModelPose<>(new RotationAngle[] {

                // Perna Direita (rightLeg)
                RotationAngle.fromDegrees(rightLeg, -9.04899, 27.75176, 3.58967),

                // Perna Inferior Direita (rightLowerLeg)
                RotationAngle.fromDegrees(rightLowerLeg, 10.05018, -2.28783, -1.41995),

                // Perna Esquerda (leftLeg)
                RotationAngle.fromDegrees(leftLeg, 4.83663, -30.52598, -5.52472),

                // Perna Inferior Esquerda (leftLowerLeg)
                RotationAngle.fromDegrees(leftLowerLeg, 2.5, 0.0, 0.0),

                // Braço Direito (rightArm)
                RotationAngle.fromDegrees(rightArm, -0.37572, -44.96077, 12.26971),

                // Antebraço Direito (rightForeArm)
                RotationAngle.fromDegrees(rightForeArm, 0.0, 80.0, 25.0),

                // Braço Esquerdo (leftArm)
                RotationAngle.fromDegrees(leftArm, 44.99527, 0.21782, -2.4905),

                // Antebraço Esquerdo (leftForeArm)
                RotationAngle.fromDegrees(leftForeArm, -1.50701, 4.76804, 72.43726),

                // Torso
                RotationAngle.fromDegrees(torso, 2.5, 0.0, 0.0),

                // Stick (stick) - Atualização da rotação e posição
                RotationAngle.fromDegrees(stick, 17.9897F, 50.4958F, 91.7697F),

                // Escudo (bone)
                RotationAngle.fromDegrees(bone, 7.5, 0.0, 0.0),

                // Bone2 (bone2)
                RotationAngle.fromDegrees(bone2, -0.00097, -1.30363, -4.91487),

                // Scarf Edge 2 (scarfEdge2)
                RotationAngle.fromDegrees(scarfEdge2, 2.0, 0.0, 0.0),

                // Bone3 (bone3)
                RotationAngle.fromDegrees(bone3, 0.0, 0.0, 1.0),

                // Bone4 (bone4)
                RotationAngle.fromDegrees(bone4, -5.0, 0.0, 0.0),

                // Skarf (skarf)
                RotationAngle.fromDegrees(skarf, 0.0, 0.0, -0.5)
        });
    }

    @Override
    protected IModelPose<WonderOfYouEntity> initIdlePose2Loop() {
        return super.initIdlePose2Loop();
    }

    protected void initActionPoses(){
        super.initActionPoses();
    }

}