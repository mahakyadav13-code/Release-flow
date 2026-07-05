import { LandingNav } from "@/components/landing/nav";
import { LandingHero } from "@/components/landing/hero";
import { LandingFeatures } from "@/components/landing/features";
import { LandingPreview } from "@/components/landing/preview";
import { LandingWorkflow } from "@/components/landing/workflow";
import { LandingCTA } from "@/components/landing/cta";
import { LandingFooter } from "@/components/landing/footer";

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-background text-foreground theme-transition">
      <LandingNav />
      <main>
        <LandingHero />
        <LandingFeatures />
        <LandingPreview />
        <LandingWorkflow />
        <LandingCTA />
      </main>
      <LandingFooter />
    </div>
  );
}
