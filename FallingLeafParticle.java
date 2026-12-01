package pl.creators.realtrees.client;

import net.minecraft.client.particle.*;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.MathHelper;

/** Liść powoli spadający z korony, kołyszący się na boki. */
public class FallingLeafParticle extends SpriteBillboardParticle {
    private final float swayPhase;
    private final float swaySpeed;
    private final float swayAmount;

    protected FallingLeafParticle(ClientWorld world, double x, double y, double z, float r, float g, float b, SpriteProvider sprites) {
        super(world, x, y, z);
        this.setSprite(sprites.getSprite(this.random));
        this.setColor(r, g, b);
        this.maxAge = 160 + this.random.nextInt(120);
        this.gravityStrength = 0.0f;
        this.velocityX = 0;
        this.velocityY = -0.025 - this.random.nextFloat() * 0.02;
        this.velocityZ = 0;
        this.velocityMultiplier = 1.0f;
        this.scale = 0.09f + this.random.nextFloat() * 0.05f;
        this.swayPhase = this.random.nextFloat() * 6.28f;
        this.swaySpeed = 0.08f + this.random.nextFloat() * 0.08f;
        this.swayAmount = 0.02f + this.random.nextFloat() * 0.025f;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.onGround) {
            this.velocityX = 0;
            this.velocityZ = 0;
            int left = this.maxAge - this.age;
            if (left < 40) this.setAlpha(Math.max(0f, left / 40f));
        } else {
            float t = this.age * this.swaySpeed + this.swayPhase;
            this.velocityX = MathHelper.sin(t) * this.swayAmount;
            this.velocityZ = MathHelper.cos(t * 0.7f) * this.swayAmount * 0.6;
            this.velocityY = -0.03 - Math.abs(MathHelper.cos(t)) * 0.02;
        }
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Factory implements ParticleFactory<SimpleParticleType> {
        private final SpriteProvider sprites;

        public Factory(SpriteProvider sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientWorld world, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new FallingLeafParticle(world, x, y, z, (float) vx, (float) vy, (float) vz, sprites);
        }
    }
}
