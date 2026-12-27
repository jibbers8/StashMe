package com.riftfall.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.riftfall.Riftfall;
import com.riftfall.core.Affix;
import com.riftfall.core.Rarity;
import com.riftfall.core.Stat;
import com.riftfall.core.Weapon;
import com.riftfall.core.WeaponType;
import com.riftfall.run.RunManager;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.List;

public class ItemRiftWeapon extends Item {
    public final WeaponType type;

    public ItemRiftWeapon(WeaponType type) {
        this.type = type;
        setUnlocalizedName("riftfall." + type.id());
        setMaxStackSize(1);
        setCreativeTab(Riftfall.TAB);
        setFull3D();
    }

    public static ItemStack stack(Weapon w) {
        ItemStack s = new ItemStack(Riftfall.WEAPONS.get(w.type));
        s.setTagInfo("weapon", write(w));
        return s;
    }

    public static NBTTagCompound write(Weapon w) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("type", w.type.name());
        t.setInteger("rarity", w.rarity.ordinal());
        t.setInteger("level", w.level);
        NBTTagList a = new NBTTagList();
        for (Affix x : w.affixes) a.appendTag(new NBTTagString(x.name()));
        t.setTag("affixes", a);
        return t;
    }

    public static Weapon read(NBTTagCompound t) {
        Weapon w = new Weapon(WeaponType.valueOf(t.getString("type")), Rarity.values()[t.getInteger("rarity")], t.getInteger("level"));
        NBTTagList a = t.getTagList("affixes", 8);
        for (int i = 0; i < a.tagCount(); i++) w.affixes.add(Affix.valueOf(a.getStringTagAt(i)));
        return w;
    }

    public Weapon weapon(ItemStack s) {
        if (s.hasTagCompound() && s.getTagCompound().hasKey("weapon")) {
            try {
                return read(s.getTagCompound().getCompoundTag("weapon"));
            } catch (IllegalArgumentException e) {
                Riftfall.LOG.warn("Ignoring malformed weapon data on " + type);
            }
        }
        return new Weapon(type, Rarity.COMMON, 0);
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        Weapon w = weapon(s);
        return chat(w.rarity) + w.fullName();
    }

    public static EnumChatFormatting chat(Rarity r) {
        switch (r) {
            case RARE: return EnumChatFormatting.BLUE;
            case EPIC: return EnumChatFormatting.LIGHT_PURPLE;
            case LEGENDARY: return EnumChatFormatting.GOLD;
            case DUO: return EnumChatFormatting.GREEN;
            default: return EnumChatFormatting.WHITE;
        }
    }

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(ItemStack s) {
        Multimap<String, AttributeModifier> m = HashMultimap.create();
        double dmg = type.kind == WeaponType.Kind.MELEE ? weapon(s).damage() - 1 : 1;
        m.put(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(), new AttributeModifier(itemModifierUUID, "Weapon modifier", dmg, 0));
        return m;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack s, EntityPlayer p, List<String> tip, boolean advanced) {
        Weapon w = weapon(s);
        tip.add(EnumChatFormatting.GRAY + w.rarity.label + " weapon");
        tip.add(EnumChatFormatting.WHITE + Stat.trim(w.damage()) + EnumChatFormatting.GRAY + " damage");
        tip.add(EnumChatFormatting.GRAY + type.trait);
        for (Affix a : w.affixes) tip.add(EnumChatFormatting.AQUA + a.stat.format(a.amount));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s) {
        return weapon(s).rarity.ordinal() >= Rarity.EPIC.ordinal();
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (type.kind == WeaponType.Kind.BOW) p.setItemInUse(s, getMaxItemUseDuration(s));
        else if (type.kind == WeaponType.Kind.STAFF && !w.isRemote) RunManager.onStaff((EntityPlayerMP) p, this);
        return s;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack s, World w, EntityPlayer p, int left) {
        if (type.kind == WeaponType.Kind.BOW && !w.isRemote) RunManager.onBow((EntityPlayerMP) p, getMaxItemUseDuration(s) - left);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack s) {
        return type.kind == WeaponType.Kind.BOW ? EnumAction.BOW : EnumAction.NONE;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return type.kind == WeaponType.Kind.BOW ? 72000 : 0;
    }
}
