package dev.toka.pl.tokaPortal.command;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.Player;
import dev.toka.pl.tokaPortal.Main;
public class WildCommand extends Command {
 public WildCommand(){super("wild",Main.text("cmd.wild.desc"));this.setUsage(Main.text("cmd.wild.usage"));this.commandParameters.clear();this.commandParameters.put("help",new CommandParameter[]{CommandParameter.newEnum(Main.text("param.action"),unique(new String[]{"help"}))});}
 public boolean execute(CommandSender sender,String label,String[] args){
  if(args.length>0&&args[0].equalsIgnoreCase("help")){Main.help(sender,"wild");return true;}
  if(!(sender instanceof Player player)){sender.sendMessage(Main.text("err.playerOnly"));return true;}
  Main.getInstance().getWildService().execute(player);return true;
 }

    /** The client merges enums by name, so the name is made from the values. */
    private static cn.nukkit.command.data.CommandEnum unique(String... values) {
        return new cn.nukkit.command.data.CommandEnum("toka_" + String.join("_", values), values);
    }
}
