package fr.reluo.transport.client;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * État de rendu d'un métro : valeurs extraites de l'entité (côté serveur logique)
 * et passées au renderer/modèle (côté client visuel) à chaque frame.
 *
 * On stocke ici tout ce dont le modèle a besoin : la progression sur le rail
 * (pour placer les 2 voitures) et la progression des portes (pour les animer).
 */
public class MetroTrainRenderState extends EntityRenderState {
    public double railProgress;
    public float doorProgress;
    public float carYawHead;
    public float carYawTail;
    /** Décalage monde de chaque voiture par rapport à l'origine de l'entité. */
    public double headOffsetX, headOffsetY, headOffsetZ;
    public double tailOffsetX, tailOffsetY, tailOffsetZ;
}
