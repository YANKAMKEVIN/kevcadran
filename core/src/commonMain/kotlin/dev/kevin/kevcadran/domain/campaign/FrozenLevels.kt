package dev.kevin.kevcadran.domain.campaign

/**
 * Les 60 coffres de la route, figés (voir [LevelCodec]). Les quatre premiers sont faits main ; les
 * suivants ont été tirés par `outils/FigerNiveaux` avec `Campaign.params` et `Campaign.seed`, puis
 * recopiés ici : changer le générateur ne change plus la route. Les tests revérifient chacun avec le solveur.
 */
object FrozenLevels {
    val ALL: List<String> =
        listOf(
            // 1. Un disque, un cran : le geste.
            "6/SLCFLC/0S/-/5/1/3",
            // 2. Deux disques, plusieurs crans, dans les deux sens.
            "6/SFLCFL,SCFLCF/0S/-/4,1/2/4",
            // 3. Le lien : le grand disque entraîne celui du centre.
            "6/SCFLCF,SLCFLC/0S/1>0/5,5/1/3",
            // 4. Trois disques et deux liens : un faux pas s’annule gratuitement.
            "6/SLFCLF,SCLFCL,SFCLFC/0S/2>1,1>0/1,5,5/2/3",
            // 5 à 60 : générés par outils/FigerNiveaux, puis figés.
            "6/FLSKLS,FLKSLK/0F/1>0/3,2/2/5",
            "6/CPSPSL,CSLSPL/0C/1>0/3,1/2/5",
            "6/FSPSLS,FPLPSL,FPSPSL/0F/1>2,2>0/4,0,1/2/5",
            "6/CPSLSL,CLSPSP,CPSPLS/0C/1>0,2>1/2,5,5/2/5",
            "6/FPLPLS,FSLPLS,FPSPLP/0F/2>0,1>0,2>1/3,5,0/2/5",
            "6/CSKSPK,CPSPKS,CKSKSP/0C/1>0,1>2,2>0/2,1,3/3/5",
            "6/CSLSLS,CFLSFL,CSLSLF/0C/2~0,2>1/5,3,1/2/4",
            "6/SKPCPK,SCKCKP,SCPCPK/0S/0~2,2>1/1,2,1/2/4",
            "6/PKSCSC,PCSKCS,PCSKSC/0P/1~2,2~0/2,5,5/2/4",
            "6/KCLSLS,KSLSLS,KCSCLC/0K/0~1,2~0/5,5,0/2/4",
            "6/PFLCLF,PCLFCL,PFCFCF,PFCLFL/0P/2~1,3>1,0>3/1,5,2,4/4/5",
            "6/SPKCPC,SPCKCK,SPKPCK/0S/2~0,1~0,1>2/0,3,5/3/5",
            "6/KLCLFL,KFLCLC,KFLCLF,KCFCLC/0K/0~1,0>3,2>3/5,4,3,2/3/5",
            "6/SLFPFP,SPLPLF,SPLPLP,SPFPFL/0S/2~3,1>2,0>3/1,2,1,2/3/5",
            "6/FPLKLK,FKPKLP,FLPKLK,FKPKPK/0F/0~2,2~3,3~1,1~2/1,3,4,4/3/5",
            "6/FPCLCL,FLPLPL,FCLCPL,FPCPCL/0F/0~2,3>1,2>3,1>2/2,1,4,3/4/5",
            "6/PLCFCL,PLFSCS,PFCSLC,#PFSFSC/0P/0~3,2~1,0>1/3,1,2,3/2/4",
            "6/LCFPSF,LPSFCF,#LPSCFS,LSPSCF/0L/3~2,0~1,3>1/1,0,5,1/2/4",
            "6/#SFKLKF,SKLFKL,SCKLFC,SFLCKC/0S/2~0,3~2,1>2/0,4,5,5/2/4",
            "6/PLCKLK,PKCSKL,#PCLSCS,PLSCKS/0P/0~2,3~2,1>3/5,0,3,4/2/4",
            "6/PKCFLK,PLCKCK,PKLFLK,#PFCKLC,PLFCLK/0P/4~3,4>0,0~3,4>1/4,5,5,2,1/4/5",
            "6/#CPKLSK,CPSKPS,CKSKPS,CPLSLP/0C/1~0,2~3,2>1,3>0/5,4,5,5/3/5",
            "6/SKFKPL,SFKPFP,SPKLKF,SPKFKF,#SPFLFK/0S/3~4,3>1,0~4,1~4/2,4,3,4,0/3/5",
            "6/CKLSLP,CSLSLS,#CKSLSL,CLPKSK,CSLKSL/0C/4~2,1>3,1>0,0>3/5,0,1,3,5/3/5",
            "6/PSFKSK,#PFLKFL,PFKSKL,PLFKLK,PLKFLK/0P/4~1,0>4,2>0,0~1,3>2/1,3,5,0,3/3/5",
            "6/#SLFPLP,SCFLFL,SLCLPC,SLCPLC,SFPLCL/0S/2~0,1~0,3>1,2~1,2>4/4,1,1,1,2/4/5",
            "8/#KFLFSKPS,KSLFSLSP,KSKLSFLF,KPKFSPFS/0K,4S/3~0,1>0,2>3/2,0,7,5/2/3",
            "8/CSLFKLCF,#CLSLKFLF,CKSFKSKS,CSLFKSKF/0C,4K/0~1,2>1,2~0/7,1,3,0/2/3",
            "8/SFSCFCLF,SCFCFPCP,#SPLPFSCF,SLSLFLPF/0S,4F/1~2,0~3,3~2/4,4,4,4/2/3",
            "8/KPFLFSFS,KLKPFLKP,KPFKFSPS,#KFKPFSPF/0K,4F/1~3,0>2,0>3/0,3,4,5/2/3",
            "8/KLCPFPLP,#KPLCFPLC,KPLKFCPC,KCFCFLCP,KLCKFLCL/0K,4F/4~1,4>3,4~0,3>1/6,1,6,1,4/4/4",
            "8/#SLKPKSLP,SPLPKLPF,SPFLKLPF,SKPSKPKF/0S,4K/3~0,1~2,1>0,3~1/5,5,4,4/3/4",
            "8/PKCPCKFK,PLPKCFKC,#PLFPCFLK,PFPKCLKL,PLPFCLKC/0P,4C/3~2,4>2,4~1,1~2/5,7,7,2,0/3/4",
            "8/FCSFSKCP,#FSPFSKCP,FKSPSFSP,FCKFSCSC,FKCPSCFK/0F,4S/2~1,4~0,2>3,3>0/4,3,5,4,3/3/4",
            "8/PKPFKFPS,#PSKSKSFK,PSFPKPSF,PSCPKFSF,PFKPKPCS/0P,4K/4~1,0>2,3>0,2~1,4~3/1,2,6,7,1/3/4",
            "8/#CLFLPLFS,CLSLPLCP,CFSFPFCF,CFLCPSLF,CFLSPFSP/0C,4P/1~0,1~4,4>0,1~2,2~0/4,6,5,7,7/4/4",
            "8/#CPLKLCLP,CLPFLPKL,CKFPLSKF,CPKSLSFL/0C,4L/2~0,1~3,3>2/3,5,0,6/3/4",
            "8/SLCKPLSF,SCPCPFKF,SFLSPCPC,#SPFLPLFK/0S,4P/0~3,1>0,1>2/1,7,1,6/3/4",
            "8/#CSKPSPFK,CLKCSLPK,CKLPSFLP,CSKLSPFS/0C,4S/1~0,3>0,3~1/7,1,3,4/3/4",
            "8/#PKSLFCLF,PLSLFLKS,PCSPFLFS,PSPSFSKF/0P,4F/1~0,2~1,2~3/5,0,3,4/3/4",
            "8/SCSFCPFC,SCLKCPCF,#SFKSCFKF,SKLSCKPL,SCSFCKFP/0S,4C/1~2,4~0,1>4,1>3/2,7,1,0,3/4/4",
            "8/KPKLPFLC,KCFCPCPF,KFSFPFSC,#KCSCPSKS/0K,4P/2~3,1~3,2~0,0>3/3,7,4,4/3/4",
            "8/KFKLCSFL,KFSKCKSF,KCLFCLPC,KLPFCPLS,#KPFPCFKL/0K,4C/0~4,3~0,2>1,0>1/1,2,2,4,3/4/5",
            "8/KFSCFCLC,#KCKCFPKC,KPSLFCPC,KPKCFCLP,KPLKFCFS/0K,4F/3~1,2>3,2~4,4>1/4,2,6,0,6/4/5",
            "8/FCSCLKLK,FSLSLPKS,FLFKLKFL,#FLSPLSKL,FKFPLPFP/0F,4L/0~3,0~4,4>2,1~3,0~1/6,7,7,5,7/4/5",
            "8/KCKPCLKL,KPSKCKLP,KFSFCFPL,#KFSPCLPF,KFPKCSFS/0K,4C/0~3,0>2,4>1,0>1,1>3/6,7,2,0,3/4/4",
            "8/PKSCLSLS,PLSFLCKS,#PKCKLSPC,PFCKLKLS/0P,4L/1~2,1~0,3~1,0>2/2,3,2,4/3/4",
            "8/FKSCKCKC,FLCFKFKP,#FPLPKFSP,FSLSKFSL/0F,4K/0~2,1~0,3>2,0~3/4,7,4,4/3/4",
            "8/CKPLKSPL,CPSPKPKF,#CSKFKFLP,CLSCKSCP/0C,4K/0~2,1~2,3~2,3~1/6,2,0,4/3/4",
            "8/#CKPKFPKS,CFLPFLKF,CFSCFKLS,CPFSFCKP/0C,4F/3~0,2~3,1>3,2~1/4,6,1,2/3/4",
            "8/KCKLCFKF,KLFKCLFL,KFKPCKLP,KFKLCSPF,#KLFKCKSF/0K,4C/1~4,1>3,2~4,0~4,1~0/1,1,6,5,7/4/4",
            "8/FLSCKSPL,FSPSKSLP,#FCKPKCSK,FSFPKCFL/0F,4K/3~2,1~3,0~1,0~2,1>2/3,4,6,7/3/4",
            "8/SFSPKCPK,#SFCPKFLF,SCSLKSLF,SLKLKFCL,SFKPKFCK/0S,4K/4~1,4~2,4~3,4~0,3>1/5,1,1,1,6/4/5",
            "8/SKCPFPSL,SCLCFKFK,SCSLFCLC,SLSKFKPC,#SLSCFSKL/0S,4F/0~4,0>3,2>1,3~4,2>0/0,3,4,7,1/4/5",
            "8/SFCFPFSL,SFCSPSLF,SCSKPCKC,#SPSFPFKF,SLCLPLFC/0S,4P/0~3,0>4,1~0,0~2,4>3,4~2/7,6,0,5,7/4/5",
            "8/CSCFLCPS,CPKSLPKS,CFCKLKFS,CFCKLCSP,#CSPKLPCL/0C,4L/1~4,2~0,3~0,3>4,0>1,3>2/0,6,3,6,3/4/4",
        )
}
